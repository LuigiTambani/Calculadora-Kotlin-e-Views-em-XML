package com.example.calculadora

import java.math.BigDecimal
import java.math.MathContext

enum class Operacao(val simbolo: String) {
    SOMA("+"),
    SUBTRACAO("−"),
    MULTIPLICACAO("×"),
    DIVISAO("÷")
}

data class Calculo(
    val primeiroTexto: String,
    val segundoTexto: String,
    val operacao: Operacao
) {
    val primeiro = lerNumero(primeiroTexto)
    val segundo = lerNumero(segundoTexto)
    val resultado = calcular()

    private fun calcular(): BigDecimal? {
        val a = primeiro ?: return null
        val b = segundo ?: return null

        return when (operacao) {
            Operacao.SOMA -> a + b
            Operacao.SUBTRACAO -> a - b
            Operacao.MULTIPLICACAO -> a * b
            Operacao.DIVISAO -> {
                if (b.signum() == 0) null else a.divide(b, MathContext.DECIMAL128)
            }
        }
    }

    private fun lerNumero(texto: String): BigDecimal? {
        if (texto.isBlank()) return BigDecimal.ZERO
        return texto.replace(',', '.').toBigDecimalOrNull()
    }
}

fun BigDecimal.formatar(): String =
    stripTrailingZeros().toPlainString().replace('.', ',')
