package com.sky.service.impl;

import com.sky.context.BaseContext;
import com.sky.entity.AddressBook;
import com.sky.exception.AddressBookBusinessException;
import com.sky.exception.UserNotLoginException;
import com.sky.mapper.AddressBookMapper;
import com.sky.service.AddressBookService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.util.List;

@Service
public class AddressBookServiceImpl implements AddressBookService {
    private final AddressBookMapper mapper;

    public AddressBookServiceImpl(AddressBookMapper mapper) {
        this.mapper = mapper;
    }

    private Long currentUserId() {
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            throw new UserNotLoginException("请先登录");
        }
        return userId;
    }

    @Override
    public List<AddressBook> list() {
        return mapper.list(currentUserId());
    }

    @Override
    public AddressBook getById(Long id) {
        AddressBook address = mapper.getById(currentUserId(), id);
        if (address == null) {
            throw new AddressBookBusinessException("地址不存在");
        }
        return address;
    }

    private void prepare(AddressBook address) {
        // 忽略前端传来的用户 ID，使用拦截器解析出的身份。
        address.setUserId(currentUserId());
        if (!StringUtils.hasText(address.getConsignee()) || !StringUtils.hasText(address.getPhone())
                || !StringUtils.hasText(address.getDetail())) {
            throw new AddressBookBusinessException("请填写收货人、手机号和详细地址");
        }
    }

    @Override
    public void save(AddressBook address) {
        prepare(address);
        mapper.insert(address);
    }

    @Override
    public void update(AddressBook address) {
        prepare(address);
        if (address.getId() == null) {
            throw new AddressBookBusinessException("请选择要修改的地址");
        }
        // 某些连接配置下原样保存也会返回 0，再查询一次判断地址是否存在。
        if (mapper.update(address) == 0) {
            getById(address.getId());
        }
    }

    @Override
    public void deleteById(Long id) {
        if (mapper.delete(currentUserId(), id) == 0) {
            throw new AddressBookBusinessException("地址不存在");
        }
    }

    @Override
    public AddressBook getDefault() {
        AddressBook address = mapper.getDefault(currentUserId());
        if (address == null) {
            throw new AddressBookBusinessException("没有查询到默认地址");
        }
        return address;
    }

    @Override
    @Transactional
    public void setDefault(Long id) {
        Long userId = currentUserId();
        // 先验证地址归属，传入无效 ID 时保留原来的默认地址。
        if (id == null || !mapper.lockIds(userId).contains(id)) {
            throw new AddressBookBusinessException("地址不存在");
        }
        mapper.setDefault(userId, id);
    }
}
