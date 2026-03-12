package com.example.firmaserver

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.firmaserver.databinding.ActivityMainBinding
import kotlinx.coroutines.*
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var pcIpAddress: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mostrarIpLocal()
        iniciarServidorTCP()

        binding.btnLimpiar.setOnClickListener {
            binding.signaturePad.clear()
        }

        binding.btnEnviar.setOnClickListener {
            if (binding.signaturePad.isEmpty) {
                Toast.makeText(this, "La firma está vacía", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            enviarFirmaAlPC(binding.signaturePad.getTransparentSignatureBitmap(true))
        }
    }

    private fun mostrarIpLocal() {
        // Obtenemos la IP de forma sencilla para mostrarla en pantalla
        CoroutineScope(Dispatchers.IO).launch {
            try {
                java.net.NetworkInterface.getNetworkInterfaces().toList().forEach { networkInterface ->
                    networkInterface.inetAddresses.toList().forEach { inetAddress ->
                        if (!inetAddress.isLoopbackAddress && inetAddress.hostAddress?.contains(".") == true) {
                            withContext(Dispatchers.Main) {
                                binding.tvConsola.append("\n[OK] IP Local: ${inetAddress.hostAddress}")
                                binding.tvConsola.append("\n[OK] Escuchando en puerto 8080...")
                                binding.tvConsola.append("\nEsperando comando desde Linux...")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun iniciarServidorTCP() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val serverSocket = ServerSocket(8080)
                while (true) {
                    val clientSocket = serverSocket.accept() // Se queda bloqueado esperando a 'nc'
                    
                    // ¡AQUÍ ESTÁ LA MAGIA! Atrapamos la IP del PC que se acaba de conectar
                    pcIpAddress = clientSocket.inetAddress.hostAddress ?: ""
                    
                    val input = BufferedReader(InputStreamReader(clientSocket.inputStream)).readLine()
                    clientSocket.close()

                    if (input != null) {
                        withContext(Dispatchers.Main) {
                            binding.tvConsola.text = "[RECEP] Conexión desde: $pcIpAddress\n[DATO] $input"
                            binding.tvMotivo.text = input
                            binding.layoutFirma.visibility = View.VISIBLE
                            binding.signaturePad.clear()
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvConsola.append("\n[ERROR] El servidor se detuvo: ${e.message}")
                }
            }
        }
    }

    private fun enviarFirmaAlPC(bitmap: Bitmap) {
        binding.tvConsola.text = "Conectando al PC ($pcIpAddress:9000) para enviar la firma..."
        binding.layoutFirma.visibility = View.GONE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val socket = Socket(pcIpAddress, 9000)
                val outStream = socket.getOutputStream()
                
                // Comprimimos el Bitmap directamente al Socket (Red)
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outStream)
                outStream.flush()
                socket.close()

                withContext(Dispatchers.Main) {
                    binding.tvConsola.append("\n[ÉXITO] Firma enviada al PC.")
                    binding.tvConsola.append("\nEscuchando en puerto 8080...")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvConsola.append("\n[ERROR] No se pudo enviar al PC. ¿Está nc escuchando en el puerto 9000?")
                    binding.layoutFirma.visibility = View.VISIBLE // Volvemos a mostrar si falla
                }
            }
        }
    }
}
