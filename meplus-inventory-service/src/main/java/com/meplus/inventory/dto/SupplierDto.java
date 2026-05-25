package com.meplus.inventory.dto;

import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class SupplierDto {
    private Long id;
    private String name;
    private String contactPerson;
    private String email;
    private String phone;
    private String address;
    private boolean active;
}
