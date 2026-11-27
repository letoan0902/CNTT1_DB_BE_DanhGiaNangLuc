package vn.rikkei.cinemabox.customer;

import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.*;

@Service
@Transactional(readOnly = true)
public class CustomerService {
    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public CustomerResponse create(CreateCustomerRequest req) {
        if (customerRepository.existsByEmail(req.email())) {
            throw new DuplicateException("Email đã tồn tại");
        }
        if (req.memberLevel() != null && !req.memberLevel().equals("STANDARD") && !req.memberLevel().equals("GOLD")) {
            throw new IllegalArgumentException("memberLevel chỉ nhận STANDARD hoặc GOLD");
        }
        Customer c = new Customer();
        c.setFullName(req.fullName().trim());
        c.setEmail(req.email());
        c.setPhone(req.phone());
        if (req.memberLevel() != null) {
            c.setMemberLevel(req.memberLevel());
        }
        Customer saved = customerRepository.save(c);
        return CustomerResponse.from(saved);
    }

    public CustomerResponse getById(Long id) {
        Customer c = customerRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + id));
        return CustomerResponse.from(c);
    }

    public PageResponse<CustomerResponse> list(int page, int size) {
        Page<Customer> p = customerRepository.findAll(
            PageRequest.of(page, size, Sort.by("id").ascending()));
        Page<CustomerResponse> dto = p.map(CustomerResponse::from);
        return PageResponse.from(dto);
    }
}
