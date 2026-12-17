package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.event.OrderPaidEvent;
import com.sky.result.PageResult;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderVO;
import lombok.Value;
import java.util.LinkedHashMap;
import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.dto.OrdersPaymentDTO;
import com.sky.dto.OrdersSubmitDTO;
import com.sky.entity.*;
import com.sky.exception.OrderBusinessException;
import com.sky.mapper.*;
import com.sky.service.AddressBookService;
import com.sky.service.OrderService;
import com.sky.vo.OrderSubmitVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    // Spring事件发布器
    private final ApplicationEventPublisher eventPublisher;
    private final OrderMapper orderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final ShoppingCartMapper shoppingCartMapper;
    private final AddressBookService addressBookService;
    private final DishMapper dishMapper;
    private final SetmealMapper setmealMapper;

    private Long currentUserId() {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new OrderBusinessException("请先登录");
        }
        return userId;
    }

    @Override
    public PageResult history(int page, int pageSize, Integer status) {
        // 用户端只接收分页和状态，归属条件始终取自 JWT。
        OrdersPageQueryDTO query = new OrdersPageQueryDTO();
        query.setUserId(currentUserId());
        query.setPage(page);
        query.setPageSize(pageSize);
        query.setStatus(status);
        return conditionSearch(query);
    }

    @Override
    public PageResult conditionSearch(OrdersPageQueryDTO query) {
        if (query.getPage() < 1 || query.getPageSize() < 1) {
            throw new OrderBusinessException("页码和每页条数必须大于 0");
        }
        PageHelper.startPage(query.getPage(), query.getPageSize());
        Page<Orders> page = orderMapper.pageQuery(query);
        return new PageResult(page.getTotal(), assemble(page));
    }

    @Override
    public OrderVO userDetails(Long id) {
        return detailsOf(orderMapper.getOwned(id, currentUserId()));
    }

    @Override
    public OrderVO adminDetails(Long id) {
        return detailsOf(orderMapper.getById(id));
    }

    private OrderVO detailsOf(Orders order) {
        if (order == null) {
            throw new OrderBusinessException("订单不存在");
        }
        return assemble(Collections.singletonList(order)).get(0);
    }

    // 按订单 ID 分组，列表和详情均展示下单时保存的商品快照。
    private List<OrderVO> assemble(List<Orders> orders) {
        if (orders.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = orders.stream().map(Orders::getId).collect(Collectors.toList());
        Map<Long, List<OrderDetail>> groups = orderDetailMapper.listByOrderIds(ids).stream()
                .collect(Collectors.groupingBy(OrderDetail::getOrderId));
        List<OrderVO> result = new ArrayList<>();
        for (Orders order : orders) {
            OrderVO vo = new OrderVO();
            BeanUtils.copyProperties(order, vo);
            List<OrderDetail> rows = groups.getOrDefault(order.getId(), Collections.emptyList());
            vo.setOrderDetailList(rows);
            vo.setOrderDishes(rows.stream().map(row -> row.getName() + " × " + row.getNumber())
                    .collect(Collectors.joining("，")));
            result.add(vo);
        }
        return result;
    }

    @Override
    public OrderStatisticsVO statistics() {
        return orderMapper.statistics();
    }

    // 目标状态由后端确定，避免通过请求体跳过接单或派送。
    @Override
    public void confirm(Long id) {
        advance(id, Orders.TO_BE_CONFIRMED, Orders.CONFIRMED);
    }

    @Override
    public void delivery(Long id) {
        advance(id, Orders.CONFIRMED, Orders.DELIVERY_IN_PROGRESS);
    }

    @Override
    public void complete(Long id) {
        advance(id, Orders.DELIVERY_IN_PROGRESS, Orders.COMPLETED);
    }

    private void advance(Long id, int from, int to) {
        if (id == null || orderMapper.advance(id, from, to) != 1) {
            throw new OrderBusinessException("订单不存在、未支付或状态已变化，请刷新订单");
        }
    }

    @Value
    private static class CartKey {
        Long dishId;
        Long setmealId;
        String flavor;

        static CartKey of(ShoppingCart item) {
            String flavor = item.getDishFlavor();
            return new CartKey(item.getDishId(), item.getSetmealId(),
                    StringUtils.hasText(flavor) ? flavor.trim() : null);
        }
    }

    @Override
    @Transactional
    public void repetition(Long id) {
        Long userId = currentUserId();
        // 和购物车增减、下单使用相同的锁，先锁用户再查询当前购物车。
        if (shoppingCartMapper.lockUser(userId) == null) {
            throw new OrderBusinessException("用户不存在");
        }
        List<OrderDetail> rows = userDetails(id).getOrderDetailList();
        if (rows.isEmpty()) {
            throw new OrderBusinessException("订单没有商品明细");
        }
        Map<CartKey, ShoppingCart> additions = new LinkedHashMap<>();
        for (OrderDetail row : rows) {
            if ((row.getDishId() == null) == (row.getSetmealId() == null)
                    || row.getNumber() == null || row.getNumber() <= 0) {
                throw new OrderBusinessException("订单商品信息异常");
            }
            ShoppingCart item = ShoppingCart.builder().userId(userId).dishId(row.getDishId())
                    .setmealId(row.getSetmealId()).number(row.getNumber())
                    .dishFlavor(row.getDishId() == null ? null : row.getDishFlavor()).build();
            CartKey key = CartKey.of(item);
            item.setDishFlavor(key.getFlavor());
            additions.merge(key, item, (first, next) -> {
                first.setNumber(Math.addExact(first.getNumber(), next.getNumber()));
                return first;
            });
        }
        // 复用下单时的批量查询，刷新单价、名称和图片。任一商品停售则整次操作失败。
        calculateProductAmount(new ArrayList<>(additions.values()));
        List<ShoppingCart> existing = shoppingCartMapper.listByUserId(userId);
        for (ShoppingCart old : existing) {
            ShoppingCart item = additions.remove(CartKey.of(old));
            if (item != null) {
                item.setId(old.getId());
                if (shoppingCartMapper.addQuantity(item) != 1) {
                    throw new OrderBusinessException("购物车已变更，请重试");
                }
            }
        }
        if (!additions.isEmpty() && shoppingCartMapper.insertBatch(new ArrayList<>(additions.values())) != additions.size()) {
            throw new OrderBusinessException("购物车商品添加不完整");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void payment(OrdersPaymentDTO dto) {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new OrderBusinessException("请先登录");
        }
        if (dto == null || !StringUtils.hasText(dto.getOrderNumber())) {
            throw new OrderBusinessException("订单号不能为空");
        }
        Integer method = dto.getPayMethod();
        if (method == null || (method != 1 && method != 2)) {
            throw new OrderBusinessException("支付方式错误");
        }

        // 只查询当前用户的订单，避免泄露其他用户的订单状态。
        String number = dto.getOrderNumber().trim();
        Orders order = orderMapper.getByNumberAndUserId(number, userId);
        if (order == null) {
            throw new OrderBusinessException("订单不存在");
        }
        if (Orders.CANCELLED.equals(order.getStatus())) {
            throw new OrderBusinessException("订单已取消");
        }
        // 已支付的订单可能已经接单或送达，重试时不能将它退回待接单。
        if (Orders.PAID.equals(order.getPayStatus())) {
            return;
        }
        if (!Orders.PENDING_PAYMENT.equals(order.getStatus()) || !Orders.UN_PAID.equals(order.getPayStatus())) {
            throw new OrderBusinessException("当前订单无法支付");
        }

        // 使用独立的更新对象，SQL 再次校验归属、订单状态和支付状态。
        Orders update = Orders.builder()
                .id(order.getId()).userId(userId)
                .status(Orders.TO_BE_CONFIRMED).payStatus(Orders.PAID)
                .payMethod(method).checkoutTime(LocalDateTime.now())
                .build();
// 更新支付状态
        int rows = orderMapper.paySuccess(update);

        if (rows == 0) {

            // 重新查询订单最新状态
            Orders latest = orderMapper.getByNumberAndUserId(
                    number, userId
            );

            if (latest == null
                    || Orders.CANCELLED.equals(latest.getStatus())
                    || !Orders.PAID.equals(latest.getPayStatus())) {

                throw new OrderBusinessException("订单状态已变化");
            }

            // 其他请求已经支付成功，避免重复推送
            return;
        }

// 只有本次真正完成支付的请求才发布事件
        eventPublisher.publishEvent(
                new OrderPaidEvent(order.getId(), order.getNumber())
        );


    }

    @Override
    @Transactional
    public OrderSubmitVO submitOrder(OrdersSubmitDTO dto) {

        // 1. 获取当前登录用户ID
        Long userId = BaseContext.getCurrentId();

        // 2. 锁定当前用户，避免并发修改购物车
        if (userId == null || shoppingCartMapper.lockUser(userId) == null) {
            throw new OrderBusinessException("用户未登录或不存在");
        }

        // 3. 校验收货地址
        if (dto.getAddressBookId() == null) {
            throw new OrderBusinessException("请选择收货地址");
        }

        AddressBook addressBook =
                addressBookService.getById(dto.getAddressBookId());

        // 4. 查询当前用户的购物车
        List<ShoppingCart> shoppingCartList =
                shoppingCartMapper.listByUserId(userId);

        // 5. 校验购物车是否为空
        if (shoppingCartList.isEmpty()) {
            throw new OrderBusinessException("购物车为空，无法下单");
        }

        // 6. 校验购物车商品数量和类型
        for (ShoppingCart cart : shoppingCartList) {

            if (cart.getNumber() == null || cart.getNumber() <= 0) {
                throw new OrderBusinessException("商品数量异常");
            }

            if ((cart.getDishId() == null) ==
                    (cart.getSetmealId() == null)) {
                throw new OrderBusinessException("商品类型异常");
            }
        }

        // 7. 按数据库当前价格计算商品金额。
        BigDecimal productAmount = calculateProductAmount(shoppingCartList);

        // 8. 校验结算金额并保存收货信息快照。
        Orders orders = buildOrder(dto, userId, addressBook, productAmount);

        // 9. MyBatis 将自增主键回填到 orders.id，供每条明细关联。
        orderMapper.insert(orders);
        Long orderId = orders.getId();
        if (orderId == null) {
            throw new OrderBusinessException("订单主键回填失败");
        }

        // 10. 每行购物车生成一条明细。保留口味、数量和刚校验的单价，明细主键由数据库生成。
        List<OrderDetail> details = new ArrayList<>(shoppingCartList.size());
        for (ShoppingCart item : shoppingCartList) {
            OrderDetail detail = new OrderDetail();
            BeanUtils.copyProperties(item, detail, "id", "userId");
            detail.setOrderId(orderId);
            details.add(detail);
        }

        // 11. 比较的是记录行数，一行商品的购买数量可以大于 1。
        if (orderDetailMapper.insertBatch(details) != details.size()) {
            throw new OrderBusinessException("订单明细保存不完整");
        }

        // 12. 仅清空当前用户的购物车。行数异常时抛出运行时异常，回滚整笔订单。
        if (shoppingCartMapper.clear(userId) != shoppingCartList.size()) {
            throw new OrderBusinessException("购物车已变更，请刷新后重试");
        }

        return OrderSubmitVO.builder()
                .id(orderId)
                .orderNumber(orders.getNumber())
                .orderAmount(orders.getAmount())
                .orderTime(orders.getOrderTime())
                .build();
    }

    Orders buildOrder(OrdersSubmitDTO dto, Long userId, AddressBook address, BigDecimal productAmount) {
        // 暂无打包费计费规则，按 0 元结算。前端金额仅用于确认价格是否变化。
        int packAmount = 0;
        BigDecimal totalAmount = productAmount.add(BigDecimal.valueOf(packAmount));
        if (dto.getAmount() == null || totalAmount.compareTo(dto.getAmount()) != 0) {
            throw new OrderBusinessException("订单金额已变化，请重新确认订单");
        }

        // 下单时保存完整地址，用户后续编辑地址簿不影响历史订单。
        String fullAddress = Objects.toString(address.getProvinceName(), "")
                + Objects.toString(address.getCityName(), "")
                + Objects.toString(address.getDistrictName(), "")
                + Objects.toString(address.getDetail(), "");

        return Orders.builder()
                .number(UUID.randomUUID().toString().replace("-", ""))
                .userId(userId)
                .status(Orders.PENDING_PAYMENT)
                .payStatus(Orders.UN_PAID)
                .orderTime(LocalDateTime.now())
                .amount(totalAmount)
                .packAmount(packAmount)
                .addressBookId(address.getId())
                .consignee(address.getConsignee())
                .phone(address.getPhone())
                .address(fullAddress)
                .payMethod(dto.getPayMethod())
                .remark(dto.getRemark())
                .estimatedDeliveryTime(dto.getEstimatedDeliveryTime())
                .deliveryStatus(dto.getDeliveryStatus() == null ? 1 : dto.getDeliveryStatus())
                .tablewareStatus(dto.getTablewareStatus() == null ? 1 : dto.getTablewareStatus())
                .tablewareNumber(dto.getTablewareNumber() == null ? 0 : dto.getTablewareNumber())
                .build();
    }

    // 在 submitOrder 的事务中调用。只更新内存中的商品快照，不写回购物车表。
    BigDecimal calculateProductAmount(List<ShoppingCart> items) {
        // 同一道菜可能有多种口味。查询时按 ID 去重，结算时仍然逐行计算。
        List<Long> dishIds = items.stream().map(ShoppingCart::getDishId)
                .filter(Objects::nonNull).distinct().sorted().collect(Collectors.toList());
        List<Long> setmealIds = items.stream().map(ShoppingCart::getSetmealId)
                .filter(Objects::nonNull).distinct().sorted().collect(Collectors.toList());

        // 先锁菜品再锁套餐，保持与管理端相同的顺序。跳过空集合以免生成 IN ()。
        Map<Long, Dish> dishes = dishIds.isEmpty() ? Collections.emptyMap()
                : dishMapper.lockByIds(dishIds).stream()
                .collect(Collectors.toMap(Dish::getId, Function.identity()));
        Map<Long, Setmeal> setmeals = setmealIds.isEmpty() ? Collections.emptyMap()
                : setmealMapper.lockByIds(setmealIds).stream()
                .collect(Collectors.toMap(Setmeal::getId, Function.identity()));

        BigDecimal total = BigDecimal.ZERO;
        for (ShoppingCart item : items) {
            BigDecimal price;
            if (item.getDishId() != null) {
                Dish dish = dishes.get(item.getDishId());
                if (dish == null || !StatusConstant.ENABLE.equals(dish.getStatus())) {
                    throw new OrderBusinessException("菜品不存在或已停售");
                }
                price = dish.getPrice();
                item.setName(dish.getName());
                item.setImage(dish.getImage());
            } else {
                Setmeal meal = setmeals.get(item.getSetmealId());
                if (meal == null || !StatusConstant.ENABLE.equals(meal.getStatus())) {
                    throw new OrderBusinessException("套餐不存在或已停售");
                }
                price = meal.getPrice();
                item.setName(meal.getName());
                item.setImage(meal.getImage());
            }
            if (price == null || price.signum() < 0) {
                throw new OrderBusinessException("商品价格异常");
            }
            // 明细保存单价，订单总额累加每行的单价 × 数量。
            item.setAmount(price);
            total = total.add(price.multiply(BigDecimal.valueOf(item.getNumber())));
        }
        return total;
    }
}
