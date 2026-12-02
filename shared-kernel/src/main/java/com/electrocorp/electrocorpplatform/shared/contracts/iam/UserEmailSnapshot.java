package com.electrocorp.electrocorpplatform.shared.contracts.iam;

/**
 * Correo de contacto de un usuario, publicado por IAM para el envio de notificaciones.
 */
public record UserEmailSnapshot(Long userId, String email) {
}
