package com.molfusion.unit;

import com.molfusion.MolFusionApplication;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * MolFusionApplication 启动类单元测试。
 */
@DisplayName("MolFusionApplication 单元测试")
class MolFusionApplicationTest {

    /**
     * 功能：configureDefaultLogFiles 设置 JVM 系统属性（日志文件路径）。
     */
    @Test
    @DisplayName("configureDefaultLogFiles 设置日志路径系统属性")
    void shouldConfigureDefaultLogFileProperties() throws Exception {
        Method method = MolFusionApplication.class.getDeclaredMethod("configureDefaultLogFiles");
        method.setAccessible(true);
        method.invoke(null);

        assertNotNull(System.getProperty("molfusion.default-log-file"));
        assertNotNull(System.getProperty("molfusion.default-dev-log-file"));
        assertNotNull(System.getProperty("molfusion.default-prod-log-file"));
    }
}
