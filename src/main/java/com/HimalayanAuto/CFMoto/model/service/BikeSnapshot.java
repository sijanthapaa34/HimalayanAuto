package com.HimalayanAuto.CFMoto.model.service;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;

@Embeddable
@Getter
@Setter
public class BikeSnapshot {
    @Column(name = "bike_brand", length = 50)
    private String brand;

    @Column(name = "bike_model", length = 80)
    private String model;

    @Column(name = "bike_reg_no", length = 30)
    private String regNo;

    @Column(name = "bike_engine_no", length = 50)
    private String engineNo;

    @Column(name = "bike_color", length = 30)
    private String color;
}