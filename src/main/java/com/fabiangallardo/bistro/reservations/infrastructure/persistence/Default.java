package com.fabiangallardo.bistro.reservations.infrastructure.persistence;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** MapStruct usa el constructor marcado así; sin esto elige el vacío (el de JPA) y no copia nada. */
@Target(ElementType.CONSTRUCTOR)
@Retention(RetentionPolicy.CLASS)
@interface Default {}
