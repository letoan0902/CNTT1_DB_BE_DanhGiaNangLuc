package vn.rikkei.cinemabox.customer;

import jakarta.validation.constraints.*;

public record CreateCustomerRequest(
    @NotBlank(message = "Tên không được để trống")
    @Size(max = 100, message = "Tên tối đa 100 ký tự")
    String fullName,

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    String email,

    String phone,

    String memberLevel
) {}
