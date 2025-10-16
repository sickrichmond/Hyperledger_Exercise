# Hyperledger Fabric Basil Tracking System

Sistema di tracciabilità per piante di basilico basato su Hyperledger Fabric.

## Struttura del Progetto

```
final_exercise/
├── chaincode-template/          # Smart contract (chaincode)
│   ├── src/main/java/org/hyperledger/fabric/samples/
│   │   ├── BasilContract.java   # Contract principale
│   │   ├── Basil.java          # Classe Basil
│   │   ├── BasilLeg.java       # Classe BasilLeg
│   │   └── Owner.java          # Classe Owner
│   └── build.gradle
├── application-template/        # Client application
│   ├── src/main/java/
│   │   ├── App.java            # Client principale
│   │   ├── Basil.java          # Copia delle classi per il client
│   │   ├── BasilLeg.java
│   │   └── Owner.java
│   └── build.gradle
└── README.md
```

## Funzionalità

- **CreateTracking**: Crea una nuova pianta con QR code e info extra
- **UpdateTracking**: Aggiorna posizione GPS e informazioni
- **StopTracking**: Rimuove pianta dal tracking
- **GetActualTracking**: Visualizza stato attuale formattato
- **GetHistory**: Mostra storia completa cronologicamente ordinata
- **TransferTracking**: Trasferisce proprietà tra organizzazioni

## Organizzazioni

- **Org1MSP**: Pittaluga & fratelli (produttore)
- **Org2MSP**: Supermarket (rivenditore)

## Come Usare

1. Deploy del chaincode su Hyperledger Fabric test network
2. Esegui il client application per interagire con la blockchain
3. Scegli organizzazione e transazione dal menu interattivo

## Caratteristiche Tecniche

- Timestamp cronologico basato su Hyperledger Fabric
- Controlli di permessi per proprietario
- Supporto per informazioni extra personalizzate
- Output formattato user-friendly
- Gestione errori completa
