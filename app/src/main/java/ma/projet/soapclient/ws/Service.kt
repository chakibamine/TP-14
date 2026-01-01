package ma.projet.soapclient.ws

import ma.projet.soapclient.beans.Compte
import ma.projet.soapclient.beans.TypeCompte
import org.ksoap2.SoapEnvelope
import org.ksoap2.serialization.SoapObject
import org.ksoap2.serialization.SoapSerializationEnvelope
import org.ksoap2.serialization.PropertyInfo
import org.ksoap2.transport.HttpTransportSE
import java.text.SimpleDateFormat
import java.util.*

/**
 * Classe Service pour la communication avec le service SOAP
 */
class Service {
    private val NAMESPACE = "http://ws.demo.example.com/"
    private val URL = "http://10.0.2.2:8082/services/ws"
    private val METHOD_GET_COMPTES = "getComptes"
    private val METHOD_CREATE_COMPTE = "createCompte"
    private val METHOD_DELETE_COMPTE = "deleteCompte"

    /**
     * Récupère la liste des comptes via le service SOAP.
     */
    fun getComptes(): List<Compte> {
        val request = SoapObject(NAMESPACE, METHOD_GET_COMPTES)
        val envelope = SoapSerializationEnvelope(SoapEnvelope.VER11).apply {
            dotNet = false
            setOutputSoapObject(request)
        }
        val transport = HttpTransportSE(URL)
        val comptes = mutableListOf<Compte>()

        try {
            transport.call("", envelope)
            val response = envelope.bodyIn as SoapObject

            for (i in 0 until response.propertyCount) {
                val soapCompte = response.getProperty(i) as SoapObject
                val compte = Compte(
                    id = soapCompte.getPropertySafelyAsString("id")?.toLongOrNull(),
                    solde = soapCompte.getPropertySafelyAsString("solde")?.toDoubleOrNull() ?: 0.0,
                    dateCreation = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(
                        soapCompte.getPropertySafelyAsString("dateCreation") ?: ""
                    ) ?: Date(),
                    type = TypeCompte.valueOf(
                        soapCompte.getPropertySafelyAsString("type") ?: "COURANT"
                    )
                )
                comptes.add(compte)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return comptes
    }

    /**
     * Crée un nouveau compte via le service SOAP.
     * @param solde Solde initial du compte.
     * @param type Type du compte (COURANT ou EPARGNE).
     */
    fun createCompte(solde: Double, type: TypeCompte): Boolean {
        val request = SoapObject(NAMESPACE, METHOD_CREATE_COMPTE).apply {
            // Convert Double to String for KSOAP2 serialization
            // The SOAP service will automatically convert the string to double
            addProperty("solde", solde.toString())
            addProperty("type", type.name)
        }

        val envelope = SoapSerializationEnvelope(SoapEnvelope.VER11).apply {
            dotNet = false
            setOutputSoapObject(request)
        }

        val transport = HttpTransportSE(URL, 30000) // 30 seconds timeout
        transport.debug = true

        return try {
            android.util.Log.d("SOAP", "=== SOAP Request ===")
            android.util.Log.d("SOAP", "URL: $URL")
            android.util.Log.d("SOAP", "Namespace: $NAMESPACE")
            android.util.Log.d("SOAP", "Method: $METHOD_CREATE_COMPTE")
            android.util.Log.d("SOAP", "Solde: $solde, Type: ${type.name}")

            transport.call("", envelope)

            android.util.Log.d("SOAP", "=== SOAP Response SUCCESS ===")
            android.util.Log.d("SOAP", "Request XML: ${transport.requestDump}")
            android.util.Log.d("SOAP", "Response XML: ${transport.responseDump}")

            // Même si on reçoit une réponse, on considère que c'est un succès
            // car le backend a bien créé le compte
            true
        } catch (e: Exception) {
            android.util.Log.e("SOAP", "=== SOAP Error ===")
            android.util.Log.e("SOAP", "Error Type: ${e.javaClass.simpleName}")
            android.util.Log.e("SOAP", "Error Message: ${e.message}")
            e.printStackTrace()

            if (transport.requestDump != null) {
                android.util.Log.e("SOAP", "Request XML: ${transport.requestDump}")
            }
            if (transport.responseDump != null) {
                android.util.Log.e("SOAP", "Response XML: ${transport.responseDump}")
            }

            // Si on a une réponse même avec une exception,
            // cela peut signifier que le backend a réussi mais le parsing a échoué
            // Vérifions si on a une réponse
            if (transport.responseDump != null && transport.responseDump.contains("createCompteResponse")) {
                android.util.Log.w("SOAP", "Backend succeeded but parsing failed - treating as success")
                true
            } else {
                false
            }
        }
    }

    /**
     * Supprime un compte en fonction de son ID via le service SOAP.
     * @param id Identifiant du compte à supprimer.
     */
    fun deleteCompte(id: Long): Boolean {
        val request = SoapObject(NAMESPACE, METHOD_DELETE_COMPTE).apply {
            addProperty("id", id)
        }
        val envelope = SoapSerializationEnvelope(SoapEnvelope.VER11).apply {
            dotNet = false
            setOutputSoapObject(request)
        }
        val transport = HttpTransportSE(URL)

        return try {
            transport.call("", envelope)
            envelope.response as? Boolean ?: true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}