package com.cstp.service;

import com.cstp.entity.Dict;
import com.cstp.entity.OperLog;
import com.cstp.mapper.DictMapper;
import com.cstp.mapper.OperLogMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * U23 字典与日志服务：启动时把 t_dict 五类字典载入内存副本，运行期不逐请求查表；
 * 后台操作日志追加写 t_oper_log，仅记操作人/动作/对象/结果/时间元数据，不落请求体原文。
 * 不设对外 HTTP 写/分页查询接口，日志由维护人员直连库只读执行。
 */
@Service
public class DictLogService {

    private final DictMapper dictMapper;
    private final OperLogMapper operLogMapper;
    private final Map<String, List<Dict>> dictCache = new ConcurrentHashMap<>();

    public DictLogService(DictMapper dictMapper, OperLogMapper operLogMapper) {
        this.dictMapper = dictMapper;
        this.operLogMapper = operLogMapper;
    }

    /** 启动载入全量启用字典，按类型分组。 */
    @PostConstruct
    public void load() {
        List<Dict> all = dictMapper.selectAll();
        dictCache.clear();
        for (Dict d : all) {
            dictCache.computeIfAbsent(d.getType(), k -> new ArrayList<>()).add(d);
        }
    }

    /** 按类型取字典项（code/name），供前端下拉与名称回显。 */
    public List<Map<String, Object>> listByType(String type) {
        List<Dict> items = dictCache.getOrDefault(type, List.of());
        List<Map<String, Object>> result = new ArrayList<>();
        for (Dict d : items) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", d.getCode());
            m.put("name", d.getName());
            result.add(m);
        }
        return result;
    }

    /** 编码转名称；字典缺失时回退编码本身。 */
    public String nameOf(String type, String code) {
        if (code == null) return null;
        for (Dict d : dictCache.getOrDefault(type, List.of())) {
            if (code.equals(d.getCode())) return d.getName();
        }
        return code;
    }

    /** 追加一条后台操作日志。result：1 成功 0 失败。 */
    public void writeLog(Long operatorId, String action, String target, int result) {
        OperLog log = new OperLog();
        log.setOperatorId(operatorId);
        log.setAction(action);
        log.setTarget(target);
        log.setResult(result);
        operLogMapper.insert(log);
    }
}
