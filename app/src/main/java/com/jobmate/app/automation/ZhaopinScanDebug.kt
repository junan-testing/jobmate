package com.jobmate.app.automation

/** 智联消息行解析诊断信息（同步后写入自动化日志，便于真机定位字段缺失）。 */
object ZhaopinScanDebug {
    @Volatile
    var lines: List<String> = emptyList()
}
