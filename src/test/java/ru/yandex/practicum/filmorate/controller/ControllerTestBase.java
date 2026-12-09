package ru.yandex.practicum.filmorate.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ControllerTestBase {
    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected MockMvc mockMvc;

    public enum Method {
        PUT {
            @Override
            public MockHttpServletRequestBuilder process(String uri) {
                return put(uri);
            }
        },
        POST {
            @Override
            public MockHttpServletRequestBuilder process(String uri) {
                return post(uri);
            }
        };

        public abstract MockHttpServletRequestBuilder process(String uri);
    }

    public String json(Map<String, Object> payload) throws Exception {
        return objectMapper.writeValueAsString(payload);
    }

    /// Добавляет объект, описанный через Map<String, Object>.
    /// Ожидает результат добавления в expectedResult
    protected ResultActions insertPayload(Map<String, Object> payload, ResultMatcher expectedResult, Method method, String uri) throws Exception {
        return mockMvc.perform(method.process(uri)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(payload)))
                .andExpect(expectedResult);
    }

    /// Добавляет объект, неправильно описанный через Map<String, Object>.
    /// Ожидает, что статус добавления BadRequest.
    public void insertBadPayload(Map<String, Object> badPayload, Method method, String uri) throws Exception {
        insertPayload(badPayload, status().isBadRequest(), method, uri);
    }

    /// Обновляет несуществующий объект. Ожидает, что статус обновления 404
    public void updateNotFoundPayload(Map<String, Object> badPayload, Method method, String uri) throws Exception {
        insertPayload(badPayload, status().isNotFound(), method, uri);
    }

    /// Добавляет объект, корректно описанный через Map<String, Object>.
    /// Ожидает, что статус добавления OK.
    public ResultActions insertCorrectPayload(Map<String, Object> userPayload, Method method, String uri) throws Exception {
        return insertPayload(userPayload, status().isOk(), method, uri);
    }
}
