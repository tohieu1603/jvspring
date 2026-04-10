package com.example.voucher_service.interfaces.rest;

import com.example.voucher_service.application.VoucherApplicationService;
import com.example.voucher_service.application.dto.ApplyVoucherResponse;
import com.example.voucher_service.application.dto.CreateVoucherRequest;
import com.example.voucher_service.application.dto.ReleaseVoucherRequest;
import com.example.voucher_service.application.dto.UpdateVoucherRequest;
import com.example.voucher_service.application.dto.ValidateVoucherRequest;
import com.example.voucher_service.application.dto.VoucherDTO;
import com.example.voucher_service.config.SecurityConfig;
import com.example.voucher_service.exception.GlobalExceptionHandler;
import com.example.voucher_service.infrastructure.security.VoucherJwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microservices.common.dto.PageResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Slice test for VoucherController.
 *
 * SecurityConfig + GlobalExceptionHandler imported so real authorization rules apply.
 * VoucherJwtAuthenticationFilter is mocked to pass through the filter chain without
 * JWT validation — role-based auth is exercised via @WithMockUser instead.
 */
@WebMvcTest(VoucherController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class VoucherControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private VoucherApplicationService voucherService;

    /**
     * Mocked to be a pass-through: calls filterChain.doFilter() so the request
     * reaches the controller. Auth is provided by @WithMockUser.
     */
    @MockitoBean
    private VoucherJwtAuthenticationFilter jwtFilter;

    /**
     * Configure the JWT filter mock to pass all requests through the chain
     * without doing any JWT validation. Called before each test via Mockito
     * lenient stubbing set up inline in each test where the filter is involved.
     *
     * We stub doFilterInternal via the public doFilter method (OncePerRequestFilter
     * delegates to doFilterInternal internally, but the mock intercepts at doFilter).
     */
    private void configurePassThroughFilter() throws Exception {
        doAnswer(invocation -> {
            HttpServletRequest req = invocation.getArgument(0);
            HttpServletResponse res = invocation.getArgument(1);
            FilterChain chain = invocation.getArgument(2);
            chain.doFilter(req, res);
            return null;
        }).when(jwtFilter).doFilter(any(), any(), any());
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private VoucherDTO makeVoucherDto() {
        return VoucherDTO.builder()
                .id(1L)
                .code("TEST10")
                .type("PERCENTAGE")
                .discountValue(BigDecimal.TEN)
                .active(true)
                .startDate(Instant.now().minus(1, ChronoUnit.DAYS))
                .endDate(Instant.now().plus(30, ChronoUnit.DAYS))
                .usedCount(0)
                .build();
    }

    private PageResponse<VoucherDTO> makePage() {
        return PageResponse.<VoucherDTO>builder()
                .content(List.of(makeVoucherDto()))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1L)
                .totalPages(1)
                .last(true)
                .first(true)
                .build();
    }

    private CreateVoucherRequest makeCreateRequest() {
        CreateVoucherRequest req = new CreateVoucherRequest();
        req.setCode("TEST10");
        req.setType("PERCENTAGE");
        req.setDiscountValue(BigDecimal.TEN);
        req.setStartDate(Instant.now().minus(1, ChronoUnit.DAYS));
        req.setEndDate(Instant.now().plus(30, ChronoUnit.DAYS));
        return req;
    }

    private ValidateVoucherRequest makeValidateRequest() {
        ValidateVoucherRequest req = new ValidateVoucherRequest();
        req.setCode("TEST10");
        req.setOrderAmount(new BigDecimal("200.00"));
        req.setUserId(42L);
        req.setOrderId("order-001");
        return req;
    }

    private ReleaseVoucherRequest makeReleaseRequest() {
        ReleaseVoucherRequest req = new ReleaseVoucherRequest();
        req.setCode("TEST10");
        req.setOrderId("order-001");
        return req;
    }

    // -----------------------------------------------------------------------
    // GET /api/vouchers/active — public endpoint, no auth required
    // -----------------------------------------------------------------------

    @Test
    void listActiveVouchers_returns200_withoutAuthentication() throws Exception {
        configurePassThroughFilter();
        given(voucherService.listActiveVouchers(anyInt(), anyInt())).willReturn(makePage());

        mockMvc.perform(get("/api/vouchers/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // -----------------------------------------------------------------------
    // GET /api/vouchers/code/{code} — public endpoint, no auth required
    // -----------------------------------------------------------------------

    @Test
    void getVoucherByCode_returns200_withoutAuthentication() throws Exception {
        configurePassThroughFilter();
        given(voucherService.getVoucherByCode("TEST10")).willReturn(makeVoucherDto());

        mockMvc.perform(get("/api/vouchers/code/TEST10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("TEST10"));
    }

    // -----------------------------------------------------------------------
    // POST /api/vouchers/validate — requires any authenticated user
    // -----------------------------------------------------------------------

    @Test
    @WithMockUser(username = "user1", roles = "USER")
    void validateAndApply_returns200_whenAuthenticated() throws Exception {
        configurePassThroughFilter();
        ApplyVoucherResponse resp = ApplyVoucherResponse.builder()
                .code("TEST10")
                .discountAmount(new BigDecimal("20.00"))
                .finalAmount(new BigDecimal("180.00"))
                .message("Voucher applied successfully")
                .build();
        given(voucherService.validateAndApply(
                eq("TEST10"), any(BigDecimal.class), eq(42L), eq("order-001"), isNull()))
                .willReturn(resp);

        mockMvc.perform(post("/api/vouchers/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(makeValidateRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("TEST10"))
                .andExpect(jsonPath("$.data.discountAmount").value(20.00));
    }

    @Test
    void validateAndApply_returns401_whenNotAuthenticated() throws Exception {
        configurePassThroughFilter();

        mockMvc.perform(post("/api/vouchers/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(makeValidateRequest())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "user1", roles = "USER")
    void validateAndApply_returns400_whenRequiredFieldsMissing() throws Exception {
        configurePassThroughFilter();
        // userId and orderId intentionally omitted — @Valid should reject
        ValidateVoucherRequest req = new ValidateVoucherRequest();
        req.setCode("TEST10");
        req.setOrderAmount(new BigDecimal("200.00"));

        mockMvc.perform(post("/api/vouchers/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // -----------------------------------------------------------------------
    // POST /api/vouchers/release — requires any authenticated user
    // -----------------------------------------------------------------------

    @Test
    @WithMockUser(username = "user1", roles = "USER")
    void releaseVoucher_returns200_whenAuthenticated() throws Exception {
        configurePassThroughFilter();
        willDoNothing().given(voucherService).releaseVoucher(anyString(), anyString());

        mockMvc.perform(post("/api/vouchers/release")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(makeReleaseRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void releaseVoucher_returns401_whenNotAuthenticated() throws Exception {
        configurePassThroughFilter();

        mockMvc.perform(post("/api/vouchers/release")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(makeReleaseRequest())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "user1", roles = "USER")
    void releaseVoucher_returns400_whenOrderIdMissing() throws Exception {
        configurePassThroughFilter();
        ReleaseVoucherRequest req = new ReleaseVoucherRequest();
        req.setCode("TEST10");
        // orderId intentionally omitted

        mockMvc.perform(post("/api/vouchers/release")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // -----------------------------------------------------------------------
    // POST /api/vouchers — ADMIN only
    // -----------------------------------------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void createVoucher_returns201_withAdminRole() throws Exception {
        configurePassThroughFilter();
        given(voucherService.createVoucher(any(CreateVoucherRequest.class))).willReturn(makeVoucherDto());

        mockMvc.perform(post("/api/vouchers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(makeCreateRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("TEST10"));
    }

    @Test
    @WithMockUser(username = "user1", roles = "USER")
    void createVoucher_returns403_withUserRole() throws Exception {
        configurePassThroughFilter();

        mockMvc.perform(post("/api/vouchers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(makeCreateRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    void createVoucher_returns401_withNoAuthentication() throws Exception {
        configurePassThroughFilter();

        mockMvc.perform(post("/api/vouchers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(makeCreateRequest())))
                .andExpect(status().isUnauthorized());
    }

    // -----------------------------------------------------------------------
    // PUT /api/vouchers/{id} — ADMIN only
    // -----------------------------------------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void updateVoucher_returns200_withAdminRole() throws Exception {
        configurePassThroughFilter();
        UpdateVoucherRequest req = new UpdateVoucherRequest();
        req.setDiscountValue(new BigDecimal("15"));
        given(voucherService.updateVoucher(anyLong(), any())).willReturn(makeVoucherDto());

        mockMvc.perform(put("/api/vouchers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @WithMockUser(username = "user1", roles = "USER")
    void updateVoucher_returns403_withUserRole() throws Exception {
        configurePassThroughFilter();
        UpdateVoucherRequest req = new UpdateVoucherRequest();
        req.setDiscountValue(new BigDecimal("15"));

        mockMvc.perform(put("/api/vouchers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    // -----------------------------------------------------------------------
    // DELETE /api/vouchers/{id}/deactivate — ADMIN only
    // -----------------------------------------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deactivateVoucher_returns200_withAdminRole() throws Exception {
        configurePassThroughFilter();
        VoucherDTO dto = VoucherDTO.builder()
                .id(1L).code("TEST10").type("PERCENTAGE")
                .discountValue(BigDecimal.TEN).active(false).usedCount(0)
                .build();
        given(voucherService.deactivateVoucher(1L)).willReturn(dto);

        mockMvc.perform(delete("/api/vouchers/1/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @WithMockUser(username = "user1", roles = "USER")
    void deactivateVoucher_returns403_withUserRole() throws Exception {
        configurePassThroughFilter();

        mockMvc.perform(delete("/api/vouchers/1/deactivate"))
                .andExpect(status().isForbidden());
    }
}
