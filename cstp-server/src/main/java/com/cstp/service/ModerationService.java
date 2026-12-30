package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.common.UserContext;
import com.cstp.constant.AdminConst;
import com.cstp.constant.GoodsConst;
import com.cstp.constant.InteractionConst;
import com.cstp.entity.Goods;
import com.cstp.entity.Report;
import com.cstp.entity.User;
import com.cstp.mapper.GoodsMapper;
import com.cstp.mapper.ReportMapper;
import com.cstp.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * U21 处置服务（UC14）：举报队列受理、举报处置、强制下架、账号封禁/注销。
 * 仅管理员可调用；商品下架经 U05 出口、未完结订单关闭经 U16 状态机，本单元不直接写订单状态；
 * 处置动作记 U23 操作日志，顺带不更新信用分。
 */
@Service
public class ModerationService {

    private final ReportMapper reportMapper;
    private final GoodsMapper goodsMapper;
    private final UserMapper userMapper;
    private final OrderStateService orderStateService;
    private final DictLogService dictLogService;

    public ModerationService(ReportMapper reportMapper, GoodsMapper goodsMapper, UserMapper userMapper,
                             OrderStateService orderStateService, DictLogService dictLogService) {
        this.reportMapper = reportMapper;
        this.goodsMapper = goodsMapper;
        this.userMapper = userMapper;
        this.orderStateService = orderStateService;
        this.dictLogService = dictLogService;
    }

    /** 管理员身份校验：未登录 1002，非管理员 1003。 */
    private Long checkAdmin() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) throw new BizException(1002, "未登录或令牌失效");
        if (user.role() == null || user.role() != AdminConst.ROLE_ADMIN) {
            throw new BizException(1003, "仅管理员可执行后台处置");
        }
        return user.userId();
    }

    /** I27 举报处置队列，按受理时间倒序，回填原因与状态名称。 */
    public List<Map<String, Object>> listReports() {
        checkAdmin();
        List<Map<String, Object>> queue = reportMapper.listQueue();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : queue) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            Object reason = row.get("reason");
            item.put("reasonName", reason == null ? null
                    : dictLogService.nameOf(AdminConst.DICT_REPORT_REASON, String.valueOf(reason)));
            int status = row.get("status") == null ? 0 : Integer.parseInt(String.valueOf(row.get("status")));
            item.put("statusName", switch (status) {
                case InteractionConst.REPORT_PASSED -> "已通过";
                case InteractionConst.REPORT_REJECTED -> "已驳回";
                default -> "待处理";
            });
            Object targetTitle = row.get("targetType").equals(InteractionConst.TARGET_GOODS)
                    ? row.get("goodsTitle") : row.get("targetNickname");
            item.put("targetDesc", targetTitle == null ? "对象已不存在" : targetTitle);
            result.add(item);
        }
        return result;
    }

    /** I28 处置举报：pass 成立通过 / reject 驳回。 */
    @Transactional
    public Map<String, Object> handleReport(Long reportId, String result) {
        Long adminId = checkAdmin();
        Report report = reportMapper.selectById(reportId);
        if (report == null) throw new BizException(1004, "举报记录不存在");
        if (report.getStatus() != InteractionConst.REPORT_PENDING) {
            throw new BizException(1004, "该举报已处置，不可重复受理");
        }

        String action;
        String target;
        if (AdminConst.RESULT_PASS.equals(result)) {
            if (report.getTargetType() == InteractionConst.TARGET_GOODS) {
                Goods goods = goodsMapper.selectById(report.getTargetId());
                if (goods != null) {
                    // 经 U05 出口强制下架并标记；未完结订单经 U16 状态机关闭，二者同事务。
                    goodsMapper.markAdminOffline(goods.getGoodsId());
                    orderStateService.adminCloseActiveOrders(goods.getGoodsId());
                }
                target = "商品#" + report.getTargetId();
            } else {
                User reported = userMapper.selectById(report.getTargetId());
                if (reported != null && reported.getStatus() == AdminConst.USER_NORMAL) {
                    userMapper.updateStatus(reported.getUserId(), AdminConst.USER_BANNED);
                }
                target = "用户#" + report.getTargetId();
            }
            reportMapper.updateStatus(reportId, InteractionConst.REPORT_PASSED);
            action = "handle_report";
            dictLogService.writeLog(adminId, action, target, AdminConst.LOG_SUCCESS);
        } else if (AdminConst.RESULT_REJECT.equals(result)) {
            reportMapper.updateStatus(reportId, InteractionConst.REPORT_REJECTED);
            target = report.getTargetType() == InteractionConst.TARGET_GOODS
                    ? "商品#" + report.getTargetId() : "用户#" + report.getTargetId();
            action = "handle_report";
            dictLogService.writeLog(adminId, action, target + "（驳回）", AdminConst.LOG_SUCCESS);
        } else {
            throw new BizException(1001, "处置结果须为 pass 或 reject");
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("reportId", reportId);
        out.put("result", result);
        out.put("message", AdminConst.RESULT_PASS.equals(result) ? "举报成立，已处置" : "举报已驳回");
        return out;
    }

    /** I29 强制下架：写明处置理由，下架后不可由卖家重新上架。 */
    @Transactional
    public Map<String, Object> offlineGoods(Long goodsId, String reason) {
        Long adminId = checkAdmin();
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) throw new BizException(1004, "商品不存在");
        if (reason == null || reason.trim().isEmpty()) {
            throw BizException.field("reason", "强制下架须写明处置理由");
        }
        goodsMapper.markAdminOffline(goodsId);
        orderStateService.adminCloseActiveOrders(goodsId);
        dictLogService.writeLog(adminId, "offline_goods", "商品#" + goodsId, AdminConst.LOG_SUCCESS);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("goodsId", goodsId);
        out.put("message", "商品已强制下架，其未完结订单已关闭");
        return out;
    }

    /** I30 账号处置：ban 封禁（拒绝登录与访问）/ close 注销（清空联系方式与头像、记录匿名化）。 */
    @Transactional
    public Map<String, Object> handleUser(Long userId, String action) {
        Long adminId = checkAdmin();
        if (userId == null) throw BizException.field("userId", "处置对象编号不能为空");
        if (userId.equals(adminId)) throw new BizException(1004, "不能处置管理员自身");
        User user = userMapper.selectById(userId);
        if (user == null) throw new BizException(1004, "用户不存在");
        if (user.getRole() != null && user.getRole() == AdminConst.ROLE_ADMIN) {
            throw new BizException(1003, "不能处置其他管理员");
        }

        if (AdminConst.ACT_BAN.equals(action)) {
            userMapper.updateStatus(userId, AdminConst.USER_BANNED);
            dictLogService.writeLog(adminId, "ban_user", "用户#" + userId, AdminConst.LOG_SUCCESS);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("userId", userId);
            out.put("message", "账号已封禁，登录与访问将被拒绝");
            return out;
        } else if (AdminConst.ACT_CLOSE.equals(action)) {
            userMapper.updateStatus(userId, AdminConst.USER_CLOSED);
            userMapper.anonymize(userId, "已注销用户");
            dictLogService.writeLog(adminId, "close_user", "用户#" + userId, AdminConst.LOG_SUCCESS);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("userId", userId);
            out.put("message", "账号已注销，联系方式与头像已清空");
            return out;
        } else {
            throw new BizException(1001, "处置动作须为 ban 或 close");
        }
    }

    /** 后台商品列表（只读），回填字典名称与状态、下架来源。 */
    public List<Map<String, Object>> listGoods() {
        checkAdmin();
        List<Map<String, Object>> rows = goodsMapper.listAllAdmin();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            item.put("conditionName", dictLogService.nameOf(AdminConst.DICT_CONDITION, String.valueOf(row.get("cond"))));
            item.put("categoryName", dictLogService.nameOf(AdminConst.DICT_CATEGORY, String.valueOf(row.get("category"))));
            item.put("landmarkName", dictLogService.nameOf(AdminConst.DICT_LANDMARK, String.valueOf(row.get("landmark"))));
            int status = row.get("status") == null ? 0 : Integer.parseInt(String.valueOf(row.get("status")));
            item.put("statusName", switch (status) {
                case GoodsConst.STATUS_SOLD -> "已售出";
                case GoodsConst.STATUS_OFF_SHELF -> "已下架";
                case GoodsConst.STATUS_EXPIRED -> "已过期";
                case GoodsConst.STATUS_LOCKED -> "已预订";
                default -> "在售";
            });
            int source = row.get("offlineSource") == null ? 0 : Integer.parseInt(String.valueOf(row.get("offlineSource")));
            item.put("offlineSourceName", source == GoodsConst.OFFLINE_SOURCE_ADMIN ? "管理员强制下架" : "卖家主动下架");
            result.add(item);
        }
        return result;
    }

    /** 后台用户列表（只读），回填角色与状态名称。 */
    public List<Map<String, Object>> listUsers() {
        checkAdmin();
        List<Map<String, Object>> rows = userMapper.listAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            int role = row.get("role") == null ? 0 : Integer.parseInt(String.valueOf(row.get("role")));
            int status = row.get("status") == null ? 0 : Integer.parseInt(String.valueOf(row.get("status")));
            item.put("roleName", role == AdminConst.ROLE_ADMIN ? "管理员" : "普通用户");
            item.put("statusName", switch (status) {
                case AdminConst.USER_BANNED -> "已封禁";
                case AdminConst.USER_CLOSED -> "已注销";
                default -> "正常";
            });
            result.add(item);
        }
        return result;
    }
}
