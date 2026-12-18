package com.petcore.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "shipping_partner")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class ShippingPartner {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "shipping_partner_id")
    private Long shippingPartnerId;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "contact_phone", length = 15)
    private String contactPhone;

    @Column(name = "base_fee", precision = 10, scale = 2)
    private BigDecimal baseFee = BigDecimal.ZERO;

    @Column(name = "ship_status", length = 50)
    private String status;

    @JsonIgnore
    @OneToMany(mappedBy = "shippingPartner")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Order> orders;
}
