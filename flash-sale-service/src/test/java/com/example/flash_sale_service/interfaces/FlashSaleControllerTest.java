package com.example.flash_sale_service.interfaces;

import com.example.flash_sale_service.application.FlashSaleApplicationService;
import com.example.flash_sale_service.application.dto.AvailabilityResponse;
import com.example.flash_sale_service.application.dto.CreateFlashSaleRequest;
import com.example.flash_sale_service.application.dto.FlashSaleDTO;
import com.example.flash_sale_service.application.dto.ParticipateResponse;
import com.example.flash_sale_service.config.SecurityConfig;
import com.example.flash_sale_service.exception.FlashSaleFullException;
import com.example.flash_sale_service.exception.FlashSaleNotFoundException;
import com.example.flash_sale_service.interfaces.rest.FlashSaleController;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.microservices.common.dto.PageResponse;
import com.microservices.common.security.AuthenticatedUser;
import com.microservices.common.security.JwtTokenValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FlashSaleController.class)
@Import(SecurityConfig.class)
class FlashSaleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FlashSaleApplicationService flashSaleService;

    @MockBean
    private JwtTokenValidator jwtTokenValidator;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    private UsernamePasswordAuthenticationToken adminAuth() {
        AuthenticatedUser user = new AuthenticatedUser(1L, "admin", List.of("ROLE_ADMIN"));
        return new UsernamePasswordAuthenticationToken(user, null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private UsernamePasswordAuthenticationToken userAuth() {
        AuthenticatedUser user = new AuthenticatedUser(42L, "user", List.of("ROLE_USER"));
        return new UsernamePasswordAuthenticationToken(user, null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    private FlashSaleDTO sampleDTO() {
        return FlashSaleDTO.builder()
                .id(1L)
                .productId("PROD-1")
                .productName("Test Product")
                .originalPrice(new BigDecimal("100.00"))
                .salePrice(new BigDecimal("60.00"))
                .totalSlots(10)
                .reservedSlots(2)
                .startTime(Instant.now().minus(1, ChronoUnit.HOURS))
                .endTime(Instant.now().plus(1, ChronoUnit.HOURS))
                .status("ACTIVE")
                .version(0L)
                .build();
    }

    // -----------------------------------------------------------------------
    // GET /api/flash-sales/active — public
    // -----------------------------------------------------------------------

    @Test
    void listActiveSales_public_returns200() throws Exception {
        PageResponse<FlashSaleDTO> page = PageResponse.<FlashSaleDTO>builder()
                .content(List.of(sampleDTO()))
                .pageNumber(0).pageSize(10).totalElements(1).totalPages(1)
                .first(true).last(true).build();
        given(flashSaleService.listActiveSales(0, 10)).willReturn(page);

        mockMvc.perform(get("/api/flash-sales/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].productId").value("PROD-1"));
    }

    // -----------------------------------------------------------------------
    // GET /api/flash-sales/{id} — public
    // -----------------------------------------------------------------------

    @Test
    void getSale_public_returns200() throws Exception {
        given(flashSaleService.getSale(1L)).willReturn(sampleDTO());

        mockMvc.perform(get("/api/flash-sales/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    void getSale_notFound_returns404() throws Exception {
        given(flashSaleService.getSale(99L)).willThrow(new FlashSaleNotFoundException(99L));

        mockMvc.perform(get("/api/flash-sales/99"))
                .andExpect(status().isNotFound());
    }

    // -----------------------------------------------------------------------
    // GET /api/flash-sales/{id}/availability — public
    // -----------------------------------------------------------------------

    @Test
    void checkAvailability_public_returns200() throws Exception {
        AvailabilityResponse avail = AvailabilityResponse.builder()
                .saleId(1L).totalSlots(10).reservedSlots(2).remainingSlots(8).available(true).build();
        given(flashSaleService.checkAvailability(1L)).willReturn(avail);

        mockMvc.perform(get("/api/flash-sales/1/availability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingSlots").value(8))
                .andExpect(jsonPath("$.data.available").value(true));
    }

    // -----------------------------------------------------------------------
    // POST /api/flash-sales — admin only
    // -----------------------------------------------------------------------

    @Test
    void createSale_admin_returns201() throws Exception {
        CreateFlashSaleRequest req = new CreateFlashSaleRequest();
        req.setProductId("PROD-1");
        req.setOriginalPrice(new BigDecimal("100.00"));
        req.setSalePrice(new BigDecimal("60.00"));
        req.setTotalSlots(10);
        req.setStartTime(Instant.now().plus(1, ChronoUnit.HOURS));
        req.setEndTime(Instant.now().plus(2, ChronoUnit.HOURS));

        given(flashSaleService.createSale(any(CreateFlashSaleRequest.class))).willReturn(sampleDTO());

        mockMvc.perform(post("/api/flash-sales")
                        .with(authentication(adminAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.productId").value("PROD-1"));
    }

    @Test
    void createSale_forbiddenForNonAdmin() throws Exception {
        CreateFlashSaleRequest req = new CreateFlashSaleRequest();
        req.setProductId("PROD-1");
        req.setOriginalPrice(new BigDecimal("100.00"));
        req.setSalePrice(new BigDecimal("60.00"));
        req.setTotalSlots(10);
        req.setStartTime(Instant.now().plus(1, ChronoUnit.HOURS));
        req.setEndTime(Instant.now().plus(2, ChronoUnit.HOURS));

        mockMvc.perform(post("/api/flash-sales")
                        .with(authentication(userAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    // -----------------------------------------------------------------------
    // POST /api/flash-sales/{id}/participate — authenticated
    // -----------------------------------------------------------------------

    @Test
    void participate_authenticated_returns200() throws Exception {
        ParticipateResponse resp = ParticipateResponse.builder()
                .saleId(1L).userId(42L).success(true).remainingSlots(7)
                .message("Successfully joined flash sale").build();
        given(flashSaleService.participate(eq(1L), eq(42L))).willReturn(resp);

        mockMvc.perform(post("/api/flash-sales/1/participate")
                        .with(authentication(userAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.success").value(true))
                .andExpect(jsonPath("$.data.remainingSlots").value(7));
    }

    @Test
    void participate_saleFullReturns409() throws Exception {
        given(flashSaleService.participate(eq(1L), eq(42L)))
                .willThrow(new FlashSaleFullException(1L));

        mockMvc.perform(post("/api/flash-sales/1/participate")
                        .with(authentication(userAuth())))
                .andExpect(status().isConflict());
    }

    @Test
    void participate_unauthorizedReturns401() throws Exception {
        // csrf() is required so the request passes the CSRF filter and reaches the auth check
        mockMvc.perform(post("/api/flash-sales/1/participate")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    // -----------------------------------------------------------------------
    // Admin lifecycle endpoints
    // -----------------------------------------------------------------------

    @Test
    void activateSale_admin_returns200() throws Exception {
        given(flashSaleService.activateSale(1L)).willReturn(sampleDTO());

        mockMvc.perform(post("/api/flash-sales/1/activate")
                        .with(authentication(adminAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    void endSale_admin_returns200() throws Exception {
        FlashSaleDTO ended = FlashSaleDTO.builder().id(1L).status("ENDED")
                .productId("PROD-1").originalPrice(BigDecimal.TEN)
                .salePrice(BigDecimal.ONE).totalSlots(10).build();
        given(flashSaleService.endSale(1L)).willReturn(ended);

        mockMvc.perform(post("/api/flash-sales/1/end")
                        .with(authentication(adminAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ENDED"));
    }

    @Test
    void cancelSale_admin_returns200() throws Exception {
        FlashSaleDTO cancelled = FlashSaleDTO.builder().id(1L).status("CANCELLED")
                .productId("PROD-1").originalPrice(BigDecimal.TEN)
                .salePrice(BigDecimal.ONE).totalSlots(10).build();
        given(flashSaleService.cancelSale(1L)).willReturn(cancelled);

        mockMvc.perform(post("/api/flash-sales/1/cancel")
                        .with(authentication(adminAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    void listAllSales_admin_returns200() throws Exception {
        PageResponse<FlashSaleDTO> page = PageResponse.<FlashSaleDTO>builder()
                .content(List.of(sampleDTO()))
                .pageNumber(0).pageSize(10).totalElements(1).totalPages(1)
                .first(true).last(true).build();
        given(flashSaleService.listAllSales(anyInt(), anyInt())).willReturn(page);

        mockMvc.perform(get("/api/flash-sales")
                        .with(authentication(adminAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }
}
