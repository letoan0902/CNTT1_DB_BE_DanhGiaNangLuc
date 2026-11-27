package vn.rikkei.cinemabox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BookingServiceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void datVeHopLe_tra201() throws Exception {
        // Customer 2 (STANDARD), showtime 3 (price=75000, available=42)
        String body = """
            {"customerId": 2, "showtimeId": 3, "quantity": 2}
            """;
        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("CONFIRMED"))
            .andExpect(jsonPath("$.totalAmount").value(150000))
            .andExpect(jsonPath("$.paymentRef").isNotEmpty());
    }

    @Test
    void khachGold_giamGia10PhanTram() throws Exception {
        // Customer 1 (GOLD), showtime 5 (price=75000, available=55)
        String body = """
            {"customerId": 1, "showtimeId": 5, "quantity": 2}
            """;
        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.totalAmount").value(135000));
    }

    @Test
    void khongDuGhe_tra409() throws Exception {
        // Showtime 7 has available_seats=8, request 9
        String body = """
            {"customerId": 2, "showtimeId": 7, "quantity": 9}
            """;
        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error").value("NOT_ENOUGH_SEATS"));
    }

    @Test
    void thanhToanTuChoi_hoanTac() throws Exception {
        // totalAmount > 1,000,000 to trigger payment failure
        // Showtime 4 price=120000, quantity=10 → 1,200,000 (or 1,080,000 for GOLD)
        // Use STANDARD customer so amount = 1,200,000 > 1,000,000
        String body = """
            {"customerId": 2, "showtimeId": 4, "quantity": 10}
            """;
        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isPaymentRequired())
            .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));

        // Verify showtime seats unchanged - book a valid amount to prove seats are still there
        String body2 = """
            {"customerId": 2, "showtimeId": 4, "quantity": 1}
            """;
        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body2))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.totalAmount").value(120000));
    }

    @Test
    void duLieuSai_tra400() throws Exception {
        String body = """
            {"customerId": null, "showtimeId": null, "quantity": null}
            """;
        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    @Test
    void khachKhongTonTai_tra404() throws Exception {
        String body = """
            {"customerId": 9999, "showtimeId": 3, "quantity": 1}
            """;
        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void huyVe_traLaiGhe() throws Exception {
        // First book a ticket
        String bookBody = """
            {"customerId": 3, "showtimeId": 9, "quantity": 2}
            """;
        String response = mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookBody))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        Long bookingId = objectMapper.readTree(response).get("id").asLong();

        // Cancel it
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Cancel again should fail
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error").value("INVALID_STATE"));
    }
}
