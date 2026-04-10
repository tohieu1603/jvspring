package com.example.shipping_service.interfaces.rest;

import com.example.shipping_service.application.ShipmentApplicationService;
import com.example.shipping_service.application.dto.CreateShipmentRequest;
import com.example.shipping_service.application.dto.ShipmentDTO;
import com.example.shipping_service.application.dto.TrackingInfoDTO;
import com.example.shipping_service.config.SecurityConfig;
import com.example.shipping_service.domain.ShipmentStatus;
import com.example.shipping_service.exception.GlobalExceptionHandler;
import com.example.shipping_service.exception.ShipmentNotFoundException;
import com.example.shipping_service.infrastructure.security.ShippingJwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microservices.common.dto.PageResponse;
import com.microservices.common.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShipmentController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class ShipmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ShipmentApplicationService shipmentService;

    // SecurityConfig requires this bean; mock it so the filter chain can be built
    @MockBean
    private ShippingJwtAuthenticationFilter shippingJwtAuthenticationFilter;

    private ShipmentDTO sampleDTO;
    private TrackingInfoDTO sampleTrackingInfo;

    // ---- authentication helpers ----

    /**
     * Builds a RequestPostProcessor that sets an authenticated AuthenticatedUser principal
     * with the given roles (matching what JwtAuthenticationFilter sets in production).
     */
    private RequestPostProcessor asUser(Long userId, String username, String... roles) {
        List<SimpleGrantedAuthority> authorities = List.of(roles)
                .stream()
                .map(r -> new SimpleGrantedAuthority(r.startsWith("ROLE_") ? r : "ROLE_" + r))
                .toList();
        AuthenticatedUser principal = new AuthenticatedUser(userId, username, List.of(roles));
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);
        return authentication(auth);
    }

    private RequestPostProcessor asRegularUser() {
        return asUser(1L, "user1", "USER");
    }

    private RequestPostProcessor asAdmin() {
        return asUser(1L, "admin", "ADMIN");
    }

    @BeforeEach
    void setUp() {
        sampleDTO = ShipmentDTO.builder()
                .id(1L)
                .orderId("ORDER-001")
                .userId(1L)
                .status(ShipmentStatus.PENDING.name())
                .recipientName("John Doe")
                .recipientPhone("0901234567")
                .addressLine("123 Main St")
                .city("Ho Chi Minh")
                .country("Vietnam")
                .build();

        sampleTrackingInfo = new TrackingInfoDTO(
                "TRK-12345", "GHN", ShipmentStatus.PENDING.name(),
                "Ho Chi Minh", null, null);
    }

    // ---- GET /api/shipments/tracking/{number} — public, no auth required ----

    @Test
    void getShipmentByTracking_returns200_withNoAuth() throws Exception {
        // given
        given(shipmentService.getTrackingInfo("TRK-12345")).willReturn(sampleTrackingInfo);

        // when / then
        mockMvc.perform(get("/api/shipments/tracking/TRK-12345"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.trackingNumber").value("TRK-12345"))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    void getShipmentByTracking_returns404_whenTrackingNotFound() throws Exception {
        // given
        given(shipmentService.getTrackingInfo("UNKNOWN"))
                .willThrow(new ShipmentNotFoundException("UNKNOWN"));

        // when / then
        mockMvc.perform(get("/api/shipments/tracking/UNKNOWN"))
                .andExpect(status().isNotFound());
    }

    // ---- GET /api/shipments/my — requires authentication ----

    @Test
    void getMyShipments_returns200_whenAuthenticated() throws Exception {
        // given
        given(shipmentService.getMyShipments(anyLong())).willReturn(List.of(sampleDTO));

        // when / then
        mockMvc.perform(get("/api/shipments/my")
                        .with(asRegularUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].orderId").value("ORDER-001"));
    }

    @Test
    void getMyShipments_returns401_whenNotAuthenticated() throws Exception {
        // when / then
        mockMvc.perform(get("/api/shipments/my"))
                .andExpect(status().isUnauthorized());
    }

    // ---- GET /api/shipments/{id} — requires authentication ----

    @Test
    void getShipment_returns200_whenAuthenticated() throws Exception {
        // given
        given(shipmentService.getShipmentForUser(eq(1L), anyLong(), anyBoolean()))
                .willReturn(sampleDTO);

        // when / then
        mockMvc.perform(get("/api/shipments/1")
                        .with(asRegularUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderId").value("ORDER-001"));
    }

    @Test
    void getShipment_returns401_whenNotAuthenticated() throws Exception {
        // when / then
        mockMvc.perform(get("/api/shipments/1"))
                .andExpect(status().isUnauthorized());
    }

    // ---- POST /api/shipments — requires ADMIN ----

    @Test
    void createShipment_returns201_withAdminRole() throws Exception {
        // given
        CreateShipmentRequest req = buildCreateRequest("ORDER-002", 2L);
        given(shipmentService.createShipment(any(CreateShipmentRequest.class))).willReturn(sampleDTO);

        // when / then
        mockMvc.perform(post("/api/shipments")
                        .with(asAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void createShipment_returns403_withUserRole() throws Exception {
        // given
        CreateShipmentRequest req = buildCreateRequest("ORDER-002", 2L);

        // when / then
        mockMvc.perform(post("/api/shipments")
                        .with(asRegularUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createShipment_returns401_withNoAuth() throws Exception {
        // given
        CreateShipmentRequest req = buildCreateRequest("ORDER-002", 2L);

        // when / then
        mockMvc.perform(post("/api/shipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    // ---- PUT /api/shipments/{id}/status — requires ADMIN ----

    @Test
    void updateStatus_returns200_withAdminRole() throws Exception {
        // given
        given(shipmentService.updateStatus(eq(1L), anyString(), any())).willReturn(sampleDTO);
        String body = "{\"status\":\"PICKED_UP\"}";

        // when / then
        mockMvc.perform(put("/api/shipments/1/status")
                        .with(asAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void updateStatus_returns403_withUserRole() throws Exception {
        // given
        String body = "{\"status\":\"PICKED_UP\"}";

        // when / then
        mockMvc.perform(put("/api/shipments/1/status")
                        .with(asRegularUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    // ---- POST /api/shipments/{id}/delivered — requires ADMIN ----

    @Test
    void markDelivered_returns200_withAdminRole() throws Exception {
        // given
        given(shipmentService.markDelivered(1L)).willReturn(sampleDTO);

        // when / then
        mockMvc.perform(post("/api/shipments/1/delivered")
                        .with(asAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void markDelivered_returns403_withUserRole() throws Exception {
        // when / then
        mockMvc.perform(post("/api/shipments/1/delivered")
                        .with(asRegularUser()))
                .andExpect(status().isForbidden());
    }

    // ---- GET /api/shipments/status/{status} — requires ADMIN ----

    @Test
    void listByStatus_returns200_withAdminRole() throws Exception {
        // given
        PageResponse<ShipmentDTO> page = PageResponse.<ShipmentDTO>builder()
                .content(List.of(sampleDTO))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1L)
                .totalPages(1)
                .first(true)
                .last(true)
                .build();
        given(shipmentService.listByStatus(eq("PENDING"), eq(0), eq(10))).willReturn(page);

        // when / then
        mockMvc.perform(get("/api/shipments/status/PENDING")
                        .with(asAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void listByStatus_returns403_withUserRole() throws Exception {
        // when / then
        mockMvc.perform(get("/api/shipments/status/PENDING")
                        .with(asRegularUser()))
                .andExpect(status().isForbidden());
    }

    // ---- private helpers ----

    private CreateShipmentRequest buildCreateRequest(String orderId, Long userId) {
        CreateShipmentRequest req = new CreateShipmentRequest();
        req.setOrderId(orderId);
        req.setUserId(userId);
        req.setRecipientName("Jane");
        req.setRecipientPhone("0912345678");
        req.setAddressLine("456 Elm St");
        req.setDistrict("Cau Giay");
        req.setCity("Hanoi");
        return req;
    }
}
