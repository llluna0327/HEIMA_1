# 订单管理练习

这里的 Java 文件放在 Maven 源码目录外，供你在 IDEA 中分步练习。先在 `sky-server/src/main/java` 下按每个文件的 `package` 建包，再用同名类或接口录入代码。项目已有订单表、DTO 和 JWT 拦截器，无需改表。练习使用 `dev` 环境。

## 1. 用户取消、商家拒单和模拟退款

按顺序看 [Mapper](01-cancel/OrderCancellationMapper.java)、[Service](01-cancel/OrderCancellationService.java)、[Controller](01-cancel/OrderCancellationController.java)。第一次只练三个文件中与 `cancelOwned` 有关的部分。掌握后再加入商家方法。

| 接口 | 允许的原状态 | 结果 |
|---|---|---|
| `PUT /user/order/cancel/{id}` | 本人待付款且未支付 | 取消，仍未支付 |
| `PUT /user/order/cancel/{id}` | 本人待接单且已支付 | 取消，模拟退款 |
| `PUT /admin/order/rejection` | 待接单且已支付 | 取消，记录拒单原因并模拟退款 |
| `PUT /admin/order/cancel` | 已接单且已支付 | 取消，记录取消原因并模拟退款 |

商家拒单请求体用 `{"id":9,"rejectionReason":"食材售罄"}`，商家取消用 `{"id":9,"cancelReason":"设备故障"}`。这里的 9 是示例订单主键。用户操作沿用 authentication 请求头，商家操作沿用 token 请求头。

**先想一想**。用户取消和商家接单同时命中待接单的订单，为什么只会有一方更新成功？对照两个 Mapper 的 WHERE 条件。先完成的更新会改变 status，后一个更新影响 0 行。只在 Java 中先查询状态无法保证这一点。

退款练习只改变本地 pay_status。接入真实支付时需要退款流水、支付平台确认和失败重试，不能在平台确认前将退款标为成功。

## 2. WebSocket 催单

按顺序看 [连接与认证](02-reminder/ReminderSocket.java)、[注册路径](02-reminder/ReminderSocketConfig.java)、[催单接口](02-reminder/OrderReminderController.java)。先把三个文件放入对应包。商家页面在登录后调用下面的函数，将已有员工 JWT 传入。示例使用本机 8080 和 Vite 5173，其他端口请同步调整来源配置。

```js
function connectReminders(adminToken, onReminder) {
  const ws = new WebSocket("ws://localhost:8080/ws/order-reminders")
  ws.onopen = () => ws.send(adminToken)
  ws.onmessage = event => {
    const message = JSON.parse(event.data)
    if (message.type === 2) onReminder(message.orderId)
  }
  return ws
}
```

商家退出登录时调用返回连接的 `close()`。用户请求 `GET /user/order/reminder/{id}`，服务端先验证订单归属、付款情况和进度，再通知在线商家。这里沿用课程的 GET 路径。单店单实例示例不保存离线消息，发送成功也无法证明员工已阅读。
