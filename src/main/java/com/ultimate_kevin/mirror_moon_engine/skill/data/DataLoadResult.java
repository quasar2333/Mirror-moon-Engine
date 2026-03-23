package com.ultimate_kevin.mirror_moon_engine.skill.data;

/**
 * 数据加载结果记录 — 跟踪单个文件的加载状态
 */
public record DataLoadResult(
        String fileName,
        Status status,
        String dataId,
        String message
) {
    public enum Status {
        /** 加载成功 */
        SUCCESS,
        /** 解码失败（JSON 格式错误或字段缺失） */
        DECODE_ERROR,
        /** 文件读取失败 */
        IO_ERROR,
        /** 已存在同 ID 定义，跳过 */
        SKIPPED
    }

    public static DataLoadResult success(String fileName, String dataId) {
        return new DataLoadResult(fileName, Status.SUCCESS, dataId, "");
    }

    public static DataLoadResult error(String fileName, Status status, String message) {
        return new DataLoadResult(fileName, status, "", message);
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }
}
