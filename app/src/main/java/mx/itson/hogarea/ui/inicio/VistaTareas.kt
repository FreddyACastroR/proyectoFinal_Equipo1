package mx.itson.hogarea.ui.inicio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class VistaTareas {
    private val _hogarId = MutableStateFlow("")
    val hogarId: StateFlow<String> = _hogarId

    private val _todoElHogar = MutableStateFlow(false)
    val todoElHogar: StateFlow<Boolean> = _todoElHogar

    fun elegirHogar(id: String) {
        _hogarId.value = id
    }

    fun verTodoElHogar(todo: Boolean) {
        _todoElHogar.value = todo
    }

    fun verHogar(id: String) {
        _hogarId.value = id
        _todoElHogar.value = true
    }

    fun reiniciar() {
        _hogarId.value = ""
        _todoElHogar.value = false
    }
}
