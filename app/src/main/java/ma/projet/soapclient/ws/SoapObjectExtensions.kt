package ma.projet.soapclient.ws

import org.ksoap2.serialization.SoapObject

/**
 * Extension function pour récupérer de manière sécurisée une propriété d'un SoapObject
 * Retourne null si la propriété n'existe pas ou est invalide
 */
fun SoapObject.getPropertySafelyAsString(name: String): String? {
    return try {
        this.getProperty(name)?.toString()
    } catch (e: Exception) {
        null
    }
}