package vn.qnu.edu.thietbiqnu.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(webEnvironment = org.springframework.boot.test.context.SpringBootTest.WebEnvironment.MOCK)
@Transactional
class ErrorHandlingTests {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void notFoundUrl_returns404ViewWithoutDebug() throws Exception {
        mockMvc.perform(get("/khong-ton-tai").with(user("4651050032").roles("USER")))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trang không tìm thấy")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("DEBUG"))));
    }

    @Test
    void regularUserAccessAdmin_returns403View() throws Exception {
        mockMvc.perform(get("/admin").with(user("4651050032").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void globalExceptionHandler_illegalArgument_returns400ViewNoStackTrace() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = new MockHttpServletRequest();
        HttpServletResponse response = new MockHttpServletResponse();

        var mv = handler.handleIllegalArgument(request, response, new IllegalArgumentException("Sai định dạng dữ liệu"));

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(mv.getViewName()).isEqualTo("error/400");
        String msg = String.valueOf(mv.getModelMap().get("errorMessage"));
        assertThat(msg).contains("không hợp lệ");
        assertThat(msg).doesNotContain("stackTrace");
        assertThat(msg).doesNotContain("getMessage");
        assertThat(msg).doesNotContain("IllegalArgumentException");
        assertThat(mv.getModelMap().get("status")).isEqualTo(400);
    }

    @Test
    void globalExceptionHandler_noResourceFound_returns404View() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = new MockHttpServletRequest();
        HttpServletResponse response = new MockHttpServletResponse();

        org.springframework.web.servlet.resource.NoResourceFoundException ex =
                new org.springframework.web.servlet.resource.NoResourceFoundException(
                        org.springframework.http.HttpMethod.GET, "/khong-ton-tai", "No static resource /khong-ton-tai");
        var mv = handler.handleNoResourceFound(request, response, ex);

        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(mv.getViewName()).isEqualTo("error/404");
        assertThat(String.valueOf(mv.getModelMap().get("status"))).isEqualTo("404");
        assertThat(String.valueOf(mv.getModelMap().get("errorMessage"))).contains("không tồn tại");
    }

    @Test
    void globalExceptionHandler_accessDenied_returns403View() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = new MockHttpServletRequest();
        HttpServletResponse response = new MockHttpServletResponse();

        var mv = handler.handleAccessDenied(request, response);

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(mv.getViewName()).isEqualTo("error/403");
        assertThat(String.valueOf(mv.getModelMap().get("status"))).isEqualTo("403");
    }
}
