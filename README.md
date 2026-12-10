# Agua Cristalina — Aplicación Android Nativa

Sistema administrativo integral de inventario comercial, ventas directas en planta, control de domiciliarios, convenios empresariales, caja diaria, insumos, nómina y cierres para **Agua Cristalina** (*¡Su Agua de Confianza!* — Orito, Putumayo).

## Arquitectura Android

- **Lenguaje y UI**: Kotlin + Jetpack Compose + Material Design 3 (edge-to-edge y soporte adaptativo para teléfonos y pantallas anchas).
- **Persistencia Local**: Room Database (SQLite con KSP y transacciones atómicas) implementando el esquema completo de 30 tablas, semillas iniciales de catálogo, configuración (`moto_rental_rate`, `cash_base_amount`) y químicos.
- **Patrón de Diseño**: MVVM (`MainViewModel` con `StateFlow`) + Repositorios (`AuthRepository`, `OperationsRepository`, `PlantCashFinanceRepository`) + Navigation Compose.
- **Seguridad y Roles**: Autenticación local con hash PBKDF2-HMAC-SHA256, recuperación de contraseña por código temporal de 15 minutos y control granular de acceso para los roles `Jefe / Propietario`, `Administrador Semana`, `Administrador Domingo`, `Operario de Planta` y `Domiciliario`.
