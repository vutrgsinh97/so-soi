package com.example.sosoi.common;

import org.springframework.http.HttpStatus;

public record ApiResponse<T>(
    int status, // status code theo chuẩn httpStatus
    T data,
    String errorCode, // errorCode là các code lỗi định nghĩa riêng của app
    String message // trả lỗi chi tiết nếu cần
) {

  public static <T> ApiResponse<T> success(T data) {
    return success(HttpStatus.OK, data);
  }

  public static <T> ApiResponse<T> success(HttpStatus status, T data) {
    return new ApiResponse<T>(status.value(), data, null, null);
  }
}
