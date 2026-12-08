package mk.ukim.finki.warehouseservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

//record e poseben tip na klasa, za prenesuvanje podatoci,
//avtomatski dobiavme konstruktor,metodi za pristap do atributite
//equals hashcode i tostring

public record RegisterShipmentRequest(

    @NotBlank String recipientName,

    @NotBlank String address,

    @NotBlank @Email String email,

    @NotBlank String location

) {}