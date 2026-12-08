package mx.itson.hogarea.api

fun casa(puedenEditar: Boolean = true, admins: Set<String> = setOf("angel")): AlmacenMemoria = AlmacenMemoria().apply {
    val nombres = mapOf("angel" to "Ángel", "ruben" to "Rubén", "andre" to "André")
    nombres.forEach { (uid, nombre) ->
        poner("usuarios/$uid", mapOf("nombre" to nombre, "correo" to "$uid@correo.com", "recordatorios" to true))
        poner(
            "hogares/casa/miembros/$uid",
            mapOf(
                "nombre" to nombre,
                "correo" to "$uid@correo.com",
                "permiso" to if (uid in admins) "ADMIN" else "MIEMBRO",
                "parentesco" to if (uid == "ruben") "Roomie" else "",
                "unidoEl" to "2026-11-01",
                "puntos" to 0,
            ),
        )
    }
    poner("usuarios/fantasma", mapOf("nombre" to "Fantasma", "correo" to "fantasma@correo.com", "recordatorios" to true))
    poner(
        "hogares/casa",
        mapOf(
            "nombre" to "Casa Nainari",
            "codigo" to "CASA-7Q29",
            "codigoVence" to "2026-12-14",
            "miembrosPuedenEditar" to puedenEditar,
            "recordatorios" to true,
            "creadorId" to "angel",
            "miembrosIds" to nombres.keys.toList(),
        ),
    )
    poner("codigos/CASA-7Q29", mapOf("hogarId" to "casa"))
}
