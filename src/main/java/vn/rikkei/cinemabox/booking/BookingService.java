package vn.rikkei.cinemabox.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.*;
import vn.rikkei.cinemabox.customer.*;
import vn.rikkei.cinemabox.showtime.*;
import vn.rikkei.cinemabox.payment.*;

@Service
public class BookingService {
    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final ShowtimeRepository showtimeRepository;
    private final PaymentGateway paymentGateway;

    public BookingService(BookingRepository bookingRepository,
                          CustomerRepository customerRepository,
                          ShowtimeRepository showtimeRepository,
                          PaymentGateway paymentGateway) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.showtimeRepository = showtimeRepository;
        this.paymentGateway = paymentGateway;
    }

    @Transactional
    public BookingResponse create(CreateBookingRequest req) {
        Customer customer = customerRepository.findById(req.customerId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Không tìm thấy khách hàng id=" + req.customerId()));

        Showtime showtime = showtimeRepository.findByIdForUpdate(req.showtimeId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Không tìm thấy suất chiếu id=" + req.showtimeId()));

        if (showtime.getAvailableSeats() < req.quantity()) {
            throw new NotEnoughSeatsException(
                "Suất chiếu không đủ ghế (còn " + showtime.getAvailableSeats() + ")");
        }

        long totalAmount = showtime.getPrice() * req.quantity();
        if ("GOLD".equals(customer.getMemberLevel())) {
            totalAmount = (long) Math.floor(totalAmount * 0.9);
        }

        String paymentRef;
        try {
            paymentRef = paymentGateway.charge(customer.getId(), totalAmount);
        } catch (PaymentFailedException e) {
            throw e;
        }

        showtime.setAvailableSeats(showtime.getAvailableSeats() - req.quantity());
        showtimeRepository.save(showtime);

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setShowtime(showtime);
        booking.setQuantity(req.quantity());
        booking.setTotalAmount(totalAmount);
        booking.setStatus("CONFIRMED");
        booking.setPaymentRef(paymentRef);
        Booking saved = bookingRepository.save(booking);

        return BookingResponse.from(saved);
    }

    @Transactional
    public BookingResponse cancel(Long id) {
        Booking booking = bookingRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé id=" + id));

        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new InvalidStateException("Vé không ở trạng thái CONFIRMED");
        }

        Showtime showtime = showtimeRepository.findByIdForUpdate(booking.getShowtime().getId())
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu"));

        booking.setStatus("CANCELLED");
        bookingRepository.save(booking);

        showtime.setAvailableSeats(showtime.getAvailableSeats() + booking.getQuantity());
        showtimeRepository.save(showtime);

        return BookingResponse.from(booking);
    }
}
