package com.ivor.openstream.ui.login

import android.content.Context
import androidx.lifecycle.ViewModel
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.ivor.openstream.data.model.Usuario
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class LoginUiState(
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val error: String? = null,
    val usuarioLogado: String? = null,
    val validade: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val db = FirebaseDatabase.getInstance().getReference("usuarios")
    private val prefs = context.getSharedPreferences("bragaflix_auth", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private var listenerUsuario: ValueEventListener? = null

    init {
        restaurarSessao()
        observarUsuarioLogado()
    }

    // ------------------------------------------------------------------
    // Restauração de sessão (ao abrir o app)
    // ------------------------------------------------------------------
    private fun restaurarSessao() {
        val usuario = prefs.getString("usuario", null)
        val validade = prefs.getString("validade", null)

        if (!usuario.isNullOrEmpty() && !validade.isNullOrEmpty() && !isExpired(validade)) {
            _uiState.update {
                it.copy(
                    isLoggedIn = true,
                    usuarioLogado = usuario,
                    validade = validade
                )
            }
        } else {
            prefs.edit().clear().commit()
        }
    }

    // ------------------------------------------------------------------
    // Login
    // ------------------------------------------------------------------
    fun login(usuario: String, senha: String) {
        _uiState.update { it.copy(isLoading = true, error = null) }

        db.orderByChild("usuario").equalTo(usuario)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val user = snapshot.children.firstOrNull()?.getValue(Usuario::class.java)

                    when {
                        user == null -> _uiState.update {
                            it.copy(isLoading = false, error = "Usuário não encontrado")
                        }
                        user.senha != senha -> _uiState.update {
                            it.copy(isLoading = false, error = "Senha incorreta")
                        }
                        !user.ativo -> _uiState.update {
                            it.copy(isLoading = false, error = "Usuário desativado")
                        }
                        isExpired(user.validade) -> _uiState.update {
                            it.copy(isLoading = false, error = "Acesso expirado em ${formatarValidade(user.validade)}")
                        }
                        else -> {
                            prefs.edit()
                                .putString("usuario", user.usuario)
                                .putString("validade", user.validade)
                                .commit()

                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isLoggedIn = true,
                                    usuarioLogado = user.usuario,
                                    validade = user.validade
                                )
                            }
                            observarUsuarioLogado()
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    _uiState.update {
                        it.copy(isLoading = false, error = "Erro de conexão")
                    }
                }
            })
    }

    // ------------------------------------------------------------------
    // Listener em tempo real no nó do usuário logado
    // ------------------------------------------------------------------
    private fun observarUsuarioLogado() {
        val usuario = prefs.getString("usuario", null)
        if (usuario.isNullOrEmpty()) return

        // Evita duplicar listeners
        pararObservacao()

        listenerUsuario = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val user = snapshot.children.firstOrNull()?.getValue(Usuario::class.java)
                when {
                    user == null -> logout()
                    !user.ativo -> logout()
                    isExpired(user.validade) -> logout()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                // Não desloga em erro de conexão; o onResume do MainActivity tenta de novo
            }
        }

        db.orderByChild("usuario").equalTo(usuario)
            .addValueEventListener(listenerUsuario!!)
    }

    private fun pararObservacao() {
        val usuario = prefs.getString("usuario", null)
        listenerUsuario?.let { listener ->
            if (!usuario.isNullOrEmpty()) {
                db.orderByChild("usuario").equalTo(usuario)
                    .removeEventListener(listener)
            }
        }
        listenerUsuario = null
    }

    // ------------------------------------------------------------------
    // Logout
    // ------------------------------------------------------------------
    fun logout() {
        pararObservacao()
        prefs.edit().clear().commit()
        _uiState.update {
            it.copy(
                isLoggedIn = false,
                usuarioLogado = null,
                validade = null
            )
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------
    private fun isExpired(validade: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(validade) ?: return true
            date.before(Date())
        } catch (e: Exception) {
            true
        }
    }

    fun formatarValidade(validade: String?): String {
        if (validade == null || validade.length != 10) return validade ?: ""
        return try {
            val sdfIso = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val sdfBr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = sdfIso.parse(validade)
            if (date != null) sdfBr.format(date) else validade
        } catch (e: Exception) {
            validade
        }
    }

    override fun onCleared() {
        super.onCleared()
        pararObservacao()
    }
}
