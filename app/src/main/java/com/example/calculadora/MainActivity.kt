package com.example.calculadora

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.text.method.DigitsKeyListener
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var primeiro: EditText
    private lateinit var segundo: EditText
    private lateinit var resultado: TextView
    private lateinit var salvar: Button
    private lateinit var memoriaVazia: TextView
    private lateinit var listaMemoria: LinearLayout
    private lateinit var botoes: Map<Operacao, Button>
    private lateinit var calculoAtual: Calculo

    private var operacaoAtual = Operacao.SOMA
    private var restaurando = false
    private val memoria = mutableListOf<Calculo>()
    private val preferencias by lazy { getSharedPreferences("calculadora", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        ajustarBarrasDoSistema()

        primeiro = findViewById(R.id.operando1)
        segundo = findViewById(R.id.operando2)
        resultado = findViewById(R.id.resultado)
        salvar = findViewById(R.id.salvar)
        memoriaVazia = findViewById(R.id.memoriaVazia)
        listaMemoria = findViewById(R.id.listaMemoria)

        botoes = mapOf(
            Operacao.SOMA to findViewById(R.id.soma),
            Operacao.SUBTRACAO to findViewById(R.id.subtracao),
            Operacao.MULTIPLICACAO to findViewById(R.id.multiplicacao),
            Operacao.DIVISAO to findViewById(R.id.divisao)
        )
        botoes.forEach { (operacao, botao) ->
            botao.setOnClickListener {
                operacaoAtual = operacao
                atualizarResultado()
            }
        }

        val observador = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (!restaurando) atualizarResultado()
            }
        }

        listOf(primeiro, segundo).forEach { campo ->
            campo.keyListener = DigitsKeyListener.getInstance("0123456789+-,.")
            campo.setRawInputType(
                InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            )
            campo.addTextChangedListener(observador)
        }

        salvar.setOnClickListener {
            memoria.add(0, calculoAtual)
            guardarMemoria()
            mostrarMemoria()
        }

        val operacaoInicial = savedInstanceState?.getString("operacao")
            ?.let { Operacao.valueOf(it) } ?: Operacao.SOMA
        mostrarCalculo(
            Calculo(
                savedInstanceState?.getString("primeiro").orEmpty(),
                savedInstanceState?.getString("segundo").orEmpty(),
                operacaoInicial
            )
        )
        carregarMemoria()
        mostrarMemoria()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("primeiro", primeiro.text.toString())
        outState.putString("segundo", segundo.text.toString())
        outState.putString("operacao", operacaoAtual.name)
    }

    @Suppress("DEPRECATION")
    private fun ajustarBarrasDoSistema() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.setDecorFitsSystemWindows(false)
            }
            findViewById<View>(R.id.tela).setOnApplyWindowInsetsListener { view, insets ->
                val margens = insets.getInsets(
                    WindowInsets.Type.systemBars() or
                        WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()
                )
                view.setPadding(margens.left, margens.top, margens.right, margens.bottom)
                insets
            }
        }
    }

    private fun atualizarResultado() {
        calculoAtual = Calculo(primeiro.text.toString(), segundo.text.toString(), operacaoAtual)
        val valor = calculoAtual.resultado

        botoes.forEach { (operacao, botao) -> botao.isEnabled = operacao != operacaoAtual }
        salvar.isEnabled = valor != null
        resultado.text = when {
            valor != null -> valor.formatar()
            calculoAtual.primeiro == null || calculoAtual.segundo == null ->
                getString(R.string.numero_invalido)
            else -> getString(R.string.divisao_por_zero)
        }
    }

    private fun mostrarCalculo(calculo: Calculo) {
        restaurando = true
        primeiro.setText(calculo.primeiroTexto)
        segundo.setText(calculo.segundoTexto)
        operacaoAtual = calculo.operacao
        restaurando = false
        atualizarResultado()
    }

    private fun carregarMemoria() {
        val registros = JSONArray(preferencias.getString("registros", "[]") ?: "[]")
        for (indice in 0 until registros.length()) {
            val registro = registros.getJSONObject(indice)
            memoria.add(
                Calculo(
                    registro.getString("primeiro"),
                    registro.getString("segundo"),
                    Operacao.valueOf(registro.getString("operacao"))
                )
            )
        }
    }

    private fun guardarMemoria() {
        val registros = JSONArray()
        memoria.forEach { calculo ->
            registros.put(
                JSONObject()
                    .put("primeiro", calculo.primeiroTexto)
                    .put("segundo", calculo.segundoTexto)
                    .put("operacao", calculo.operacao.name)
            )
        }
        preferencias.edit().putString("registros", registros.toString()).apply()
    }

    private fun mostrarMemoria() {
        memoriaVazia.visibility = if (memoria.isEmpty()) View.VISIBLE else View.GONE
        listaMemoria.removeAllViews()

        memoria.forEachIndexed { indice, calculo ->
            val linha = layoutInflater.inflate(R.layout.item_memoria, listaMemoria, false)
            val texto = getString(
                R.string.expressao,
                calculo.primeiro?.formatar(),
                calculo.operacao.simbolo,
                calculo.segundo?.formatar(),
                calculo.resultado?.formatar()
            )

            linha.findViewById<TextView>(R.id.expressao).apply {
                text = texto
                contentDescription = getString(R.string.restaurar_calculo, texto)
                setOnClickListener {
                    mostrarCalculo(calculo)
                    findViewById<ScrollView>(R.id.tela).smoothScrollTo(0, 0)
                }
            }
            linha.findViewById<Button>(R.id.excluir).apply {
                contentDescription = getString(R.string.excluir_calculo, texto)
                setOnClickListener {
                    memoria.removeAt(indice)
                    guardarMemoria()
                    mostrarMemoria()
                }
            }
            listaMemoria.addView(linha)
        }
    }
}
