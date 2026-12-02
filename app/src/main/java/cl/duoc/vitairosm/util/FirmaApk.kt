package cl.duoc.vitairosm.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

/** Datos del certificado con que se firmó el APK instalado. */
data class InfoFirmaApk(
    val esRelease: Boolean,
    val titular: String,
    val algoritmo: String,
    val sha256Certificado: String,
    val validoHasta: Long?,
    val versionName: String,
    val versionCode: Long,
    val paquete: String
)

/**
 * Lee en tiempo de ejecución el certificado X.509 del APK instalado.
 * - Al ejecutar con ▶ desde Android Studio se firma con "CN=Android Debug" (modo prueba).
 * - Al instalar el APK firmado con vitairos-academico.jks se muestra el certificado propio.
 * La huella SHA-256 es la misma que entrega `apksigner verify --print-certs`
 * ("Signer #1 certificate SHA-256 digest") y la registrada en docs/FIRMA_APK.txt.
 */
object FirmaApk {

    @Suppress("DEPRECATION")
    fun leer(context: Context): InfoFirmaApk {
        val pm = context.packageManager
        val paquete = context.packageName
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(paquete, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageInfo(paquete, PackageManager.GET_SIGNATURES)
            }
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                info.versionCode.toLong()
            }
            val bytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val firma = info.signingInfo
                (firma?.apkContentsSigners?.firstOrNull() ?: firma?.signingCertificateHistory?.firstOrNull())
                    ?.toByteArray()
            } else {
                info.signatures?.firstOrNull()?.toByteArray()
            }
            val base = InfoFirmaApk(
                esRelease = false,
                titular = "Sin certificado detectado",
                algoritmo = "-",
                sha256Certificado = "-",
                validoHasta = null,
                versionName = info.versionName ?: "-",
                versionCode = versionCode,
                paquete = paquete
            )
            if (bytes == null) return base

            val cert = CertificateFactory.getInstance("X.509")
                .generateCertificate(ByteArrayInputStream(bytes)) as X509Certificate
            val titular = cert.subjectX500Principal.name
            base.copy(
                // Android Studio firma las compilaciones de prueba con "CN=Android Debug"
                esRelease = !titular.contains("Android Debug", ignoreCase = true),
                titular = titular,
                algoritmo = cert.sigAlgName ?: "-",
                sha256Certificado = MessageDigest.getInstance("SHA-256").digest(bytes)
                    .joinToString(":") { "%02X".format(it) },
                validoHasta = cert.notAfter?.time
            )
        } catch (e: Exception) {
            InfoFirmaApk(
                esRelease = false,
                titular = "No se pudo leer la firma",
                algoritmo = "-",
                sha256Certificado = "-",
                validoHasta = null,
                versionName = "-",
                versionCode = 0L,
                paquete = paquete
            )
        }
    }
}
