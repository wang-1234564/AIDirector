package com.aidirector.screenplay.ai;

public class DeepSeekLengthException extends DeepSeekException {

    public DeepSeekLengthException() {
        super("DeepSeek 输出因长度限制被截断，请缩小章节批次或减少场景数量");
    }
}
