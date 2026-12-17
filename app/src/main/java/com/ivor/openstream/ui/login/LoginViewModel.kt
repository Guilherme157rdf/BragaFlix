package com.ivor.openstream.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivor.openstream.data.model.Usuario
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import dagger.hilt.android.lifecycle.HiltViewModel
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
    val error: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor() : ViewModel() {

    private val db = FirebaseDatabase.getInstance().getReference("usuarios")

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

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
                            it.copy(isLoading = false, error = "Acesso expirado")
                        }
                        else -> _uiState.update {
                            it.copy(isLoading = false, isLoggedIn = true)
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

    private fun isExpired(validade: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(validade) ?: return true
            date.before(Date())
        } catch (e: Exception) {
            true
        }
    }
}
