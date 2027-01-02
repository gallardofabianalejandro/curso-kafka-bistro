package com.fabiangallardo.bistro.tables.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "tables", name = "dining_table")
class DiningTableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    @Column(name = "table_number", nullable = false, unique = true, length = 10)
    private String tableNumber = "";

    @Column(nullable = false)
    private int capacity;

    protected DiningTableEntity() {}

    public @Nullable Long getId() {
        return id;
    }

    public String getTableNumber() {
        return tableNumber;
    }

    public int getCapacity() {
        return capacity;
    }
}
