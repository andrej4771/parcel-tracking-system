package mk.ukim.finki.warehouseservice.dto;

// ova ke se koristi koga se registrira nova pratka 
// Замисли дека ShipmentEvent е плик, а payload е писмото внатре. :D
// Пликот секогаш ги содржи истите информации,
//  но писмото може да биде различно во зависност од примачот.
// Затоа користиме Generics (<T>).


//bidejki moze da bide ili ShipmentEvent<CustomerPayload>
//ili ShipmentEvent<NotificationPayload>
public record ShipmentEvent<T>(

        String eventId, //id nastan
        String eventType, //tip nastan
        int schemaVersion, 
        String trackingNumber, 
        long shipmentVersion,
        String occurredAt,
        T payload //konkretni podatoci za nastanot
) {}


// Една пратка може да има десет различни настани, 
// но сите ќе имаат ист trackingNumber.