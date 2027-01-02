package com.fabiangallardo.bistro.tables.domain.port.in;

public interface LockTableUseCase {

    /** Bloquea la mesa hasta que termine la transacción abierta por quien llama. */
    void lock(long tableId);
}
