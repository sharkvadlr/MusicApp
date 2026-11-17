package com.example.music_app

import android.content.Intent
import android.media.Image
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.music_app.model.Album
import com.example.music_app.model.ITunesResponse
import com.example.music_app.network.RetrofitClient
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HomeActivity : AppCompatActivity() {

    private lateinit var tvResultado : TextView
    private lateinit var contenedorIndie : LinearLayout
    private lateinit var contenedorRap : LinearLayout
    private lateinit var contenedorArtista : LinearLayout
    private lateinit var bottomNavigation : BottomNavigationView
    private lateinit var auth: FirebaseAuth
    private lateinit var credentialManager: CredentialManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        bottomNavigation = findViewById(R.id.bottomNavigation)
        tvResultado = findViewById(R.id.tvResultado)
        contenedorIndie = findViewById(R.id.contenedorIndie)
        contenedorRap = findViewById(R.id.contenedorRap)
        contenedorArtista = findViewById(R.id.contenedorArtista)

        auth = FirebaseAuth.getInstance()
        credentialManager = CredentialManager.create(this)

        menuNavegacion()

        // TODO: Agregar método de llamado de álbum
        obtenerAlbum("indie", contenedorIndie)
        obtenerAlbum("rap", contenedorRap)
        obtenerAlbum("logic", contenedorArtista)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }
    }

    // METODO PARA OBTENER INFORMACIÓN DEL ALBUM
    private fun obtenerAlbum(genero : String, contenedor : LinearLayout){

        // Hacer el llamado de la construcción de la URL
        RetrofitClient.api.obtenerAlbumGenero(
            genero = genero,
            pais = "MX",
            media = "music",
            entidad = "album",
            limite = 10
        ).enqueue(object : Callback<ITunesResponse?> {
            // MÉTODO EN CASO DE QUE LA RESPUESTA SEA CORRECTA
            override fun onResponse(
                call: Call<ITunesResponse?>,
                response: Response<ITunesResponse?>
            ) {
                // Variable para guardar el numero de los albums consultados
                // Variable que guarda una lista de tipo album
                val albums = response.body()?.results ?: emptyList()

                // Validar si la variable albums tiene información
                if(albums.isNotEmpty()){
                    tvResultado.visibility = View.GONE
                    mostrarAlbums(albums, contenedor)

                }else{
                    Toast.makeText(this@HomeActivity, "No hay respuesta del API", Toast.LENGTH_SHORT).show()
                }

            }
            // MÉTODO PARA HACER UNA ACCIÓN SI EL API FALLA
            override fun onFailure(call: Call<ITunesResponse?>, t: Throwable) {
                Toast.makeText(this@HomeActivity, "Error en el API", Toast.LENGTH_SHORT).show()
            }
        })


    }

    // Metodo para mostrar el listado de datos de un api
    private fun mostrarAlbums(albums: List<Album>, contenedor: LinearLayout){
        // OBLIGATORIO: EVITAR ELEMENTOS DUPLICADOS
        contenedor.removeAllViews()
        // CICLO PARA RECORRER LAS MÚLTIPLES PETICIONES A UN API
        for(album in albums){
            //USAR EL LinearLayout con el contenedor
            val vistaAlbum = layoutInflater.inflate(
                R.layout.item_album,
                contenedor,
                false
            )

            val imgPortada = vistaAlbum.findViewById<ImageView>(R.id.imgPortadaAlbum)
            val tvNombreAlbum = vistaAlbum.findViewById<TextView>(R.id.tvNombreAlbum)
            val tvNombreArtista = vistaAlbum.findViewById<TextView>(R.id.tvNombreArtista)

            // Asignando los nombres obtenidos del API
            tvNombreAlbum.text = album.collectionName ?: "Album sin nombre"
            tvNombreArtista.text = album.artistName ?: "Artista desconocido"

            // Mostrar la imagen en la tarjeta
            Glide.with(this@HomeActivity)
                .load(album.obtenerImagenGrande())
                .into(imgPortada)


            // EVENTO
            vistaAlbum.setOnClickListener {
                //Necesitamos obtener el ID
                val idAlbum = album.collectionId

                //Validación para saber que se cuenta con ID
                if(idAlbum != null){

                    val intent = Intent(this@HomeActivity, DetailsActivity::class.java)

                    //Enviar datos
                    intent.putExtra("ID_ALBUM", idAlbum)
                    intent.putExtra("NOMBRE_ALBUM", album.collectionName)
                    intent.putExtra("ARTISTA_ALBUM", album.artistName)
                    intent.putExtra("GENERO_ALBUM", album.primaryGenreName)
                    intent.putExtra("CANCIONES_ALBUM", album.trackCount)
                    intent.putExtra("FECHA_ALBUM", album.releaseDate)
                    intent.putExtra("IMAGEN_ALBUM", album.obtenerImagenGrande())

                    startActivity(intent)
                }
            }
            // Asignar la vista del contenedor a las tarjetas de albums4
            contenedor.addView(vistaAlbum)
        }
    }

    //METODO PARA EL FUNCIONAMIENTO DEL MENU
    private fun menuNavegacion(){

        //Verificar la opcion seleccionada del menu
        bottomNavigation.selectedItemId = R.id.nav_inicio

        bottomNavigation.setOnItemSelectedListener { item ->

            when(item.itemId){

                R.id.nav_inicio -> {
                    true
                }

                R.id.nav_favoritos -> {
                    val intent = Intent(this, FavoritesActivity::class.java)
                    startActivity(intent)
                    true
                }

                R.id.nav_salir -> {
                    cerrarSesionGoogle()
                    true
                }

                else -> false
            }

        }
    }

    // METODO PARA CERRAR SESION
    private fun cerrarSesionGoogle(){
        auth.signOut()
        lifecycleScope.launch {

            try {
                credentialManager.clearCredentialState(
                    ClearCredentialStateRequest()
                )

            }catch (e : Exception){
                Toast.makeText(this@HomeActivity, "Error al cerrar sesion", Toast.LENGTH_SHORT).show()
            }

            val intent = Intent(this@HomeActivity, MainActivity::class.java)

            //Configurar el Intent para que inicie la aplicacion desde cero
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)

        }

    }

}