package com.goai.chessboard.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "go.ai")
public class AiEngineProperties {
    private boolean enableKataGo = false;
    private String kataGoPath = "";
    private String modelPath = "";
    private String humanModelPath = "";
    private String configPath = "";
    private int thinkTimeMs = 1200;
    private int hardTimeoutMs = 2000;

    public boolean isEnableKataGo() {
        return enableKataGo;
    }

    public void setEnableKataGo(boolean enableKataGo) {
        this.enableKataGo = enableKataGo;
    }

    public String getKataGoPath() {
        return kataGoPath;
    }

    public void setKataGoPath(String kataGoPath) {
        this.kataGoPath = kataGoPath;
    }

    public String getModelPath() {
        return modelPath;
    }

    public void setModelPath(String modelPath) {
        this.modelPath = modelPath;
    }

    public String getHumanModelPath() {
        return humanModelPath;
    }

    public void setHumanModelPath(String humanModelPath) {
        this.humanModelPath = humanModelPath;
    }

    public String getConfigPath() {
        return configPath;
    }

    public void setConfigPath(String configPath) {
        this.configPath = configPath;
    }

    public int getThinkTimeMs() {
        return thinkTimeMs;
    }

    public void setThinkTimeMs(int thinkTimeMs) {
        this.thinkTimeMs = thinkTimeMs;
    }

    public int getHardTimeoutMs() {
        return hardTimeoutMs;
    }

    public void setHardTimeoutMs(int hardTimeoutMs) {
        this.hardTimeoutMs = hardTimeoutMs;
    }
}
