package com.example.homework;

import com.example.homework.common.ApiResponse;
import com.example.homework.controller.UserController;
import com.example.homework.domain.User;
import com.example.homework.repository.UserRepository;
import com.example.homework.security.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 该测试类刻意不加 @Transactional：必须复现真实链路中
 * AuthInterceptor 在事务外加载实体、控制器再读取延迟关联的场景。
 */
@SpringBootTest
class ProfileLazyInitTest {

    @Autowired
    private UserController userController;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    @DisplayName("学生访问个人中心不应因延迟加载抛出 LazyInitializationException")
    void studentProfileLoadsClassAndMajor() {
        // 拦截器在事务外取到实体，与线上行为一致
        User student = userRepository.findByUsername("2023010101").orElseThrow();
        UserContext.set(student);

        ApiResponse response = userController.profile();
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.data();

        assertNotNull(data.get("clazzName"), "个人中心必须返回所属班级");
        assertNotNull(data.get("majorName"), "个人中心必须返回所属专业");
        assertTrue(String.valueOf(data.get("clazzName")).contains("班"));
    }
}
