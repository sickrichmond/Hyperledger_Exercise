/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.hyperledger.fabric.samples;

import java.util.ArrayList;
import java.util.List;

import org.hyperledger.fabric.contract.Context;
import org.hyperledger.fabric.contract.ContractInterface;
import org.hyperledger.fabric.contract.annotation.Contact;
import org.hyperledger.fabric.contract.annotation.Contract;
import org.hyperledger.fabric.contract.annotation.Default;
import org.hyperledger.fabric.contract.annotation.Info;
import org.hyperledger.fabric.contract.annotation.License;
import org.hyperledger.fabric.contract.annotation.Transaction;
import org.hyperledger.fabric.shim.ChaincodeException;
import org.hyperledger.fabric.shim.ChaincodeStub;
import org.hyperledger.fabric.shim.ledger.KeyValue;
import org.hyperledger.fabric.shim.ledger.QueryResultsIterator;

import com.owlike.genson.Genson;

@Contract(
        name = "basic",
        info = @Info(
                title = "My Smart contract",
                description = "The hyperlegendary asset transfer",
                version = "1.0",
                license = @License(
                        name = "Apache 2.0 License",
                        url = "http://www.apache.org/licenses/LICENSE-2.0.html"),
                contact = @Contact(
                        email = "a.transfer@example.com",
                        name = "Adrian Transfer",
                        url = "https://hyperledger.example.com")))
@Default
public final class BasilContract implements ContractInterface {

    private final Genson genson = new Genson();

    private boolean qrUsed(final Context ctx, final String qrCode) {
        ChaincodeStub stub = ctx.getStub();

        String prefix = "BASIL_" + qrCode + "_";
        
        try (QueryResultsIterator<KeyValue> results = stub.getStateByRange(prefix, prefix + Character.MAX_VALUE)) {
            return results.iterator().hasNext();
        } catch (Exception e) {
            throw new ChaincodeException("Error checking if QR is used: " + e.getMessage(), "QR_CHECK_ERROR");
        }
    }

    private boolean isOwner(Context ctx, String qrCode) {
        ChaincodeStub stub = ctx.getStub();
        String currentOrg = ctx.getClientIdentity().getMSPID();
        
        String prefix = "BASIL_" + qrCode + "_";

        try (QueryResultsIterator<KeyValue> results = stub.getStateByRange(prefix, prefix + Character.MAX_VALUE)) {
            BasilLeg latest = null;

            for (KeyValue kv : results) {
                BasilLeg leg = genson.deserialize(kv.getStringValue(), BasilLeg.class);
                if (latest == null || leg.getTimestamp() > latest.getTimestamp()) {
                    latest = leg;
                }
            }

            if (latest != null) {
                String actualOwner = latest.getBasil().getOwner().getOrg();
                return currentOrg.equals(actualOwner);
            }
        } catch (Exception e) {
            // Log error but continue
        }

        return false;
    }

    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public String CreateTracking(final Context ctx, final String qrCode, final String extraInfo) {
        ChaincodeStub stub = ctx.getStub();

        if(qrUsed(ctx, qrCode)){
            throw new ChaincodeException("This QR code is not available", "QR_NOT_AVAILABLE");
        }

        String org = ctx.getClientIdentity().getMSPID();
        String user = ctx.getClientIdentity().getId();

        Owner owner = new Owner(org, user);
        Basil basilObj = new Basil(qrCode, owner, extraInfo);
        
        // USA TIMESTAMP DELLA TRANSAZIONE HYPERLEDGER
        long ts = stub.getTxTimestamp().toEpochMilli();
        
        // GPS POSITION rimane vuoto come da specifiche originali
        BasilLeg newBasilLeg = new BasilLeg(ts, "", basilObj);

        String key = "BASIL_" + qrCode + "_" + ts;
        String basiLegSerialized = genson.serialize(newBasilLeg);
        stub.putStringState(key, basiLegSerialized);

        return "Tracking created for basil with QR: " + qrCode + 
               (extraInfo.isEmpty() ? "" : " with info: " + extraInfo);
    }

    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public String UpdateTracking(final Context ctx, final String qrCode, final String gpsPosition, final String extraInfo) {
        ChaincodeStub stub = ctx.getStub();

        // Trova direttamente il BasilLeg più recente
        String prefix = "BASIL_" + qrCode + "_";
        BasilLeg latest = null;

        try (QueryResultsIterator<KeyValue> results = stub.getStateByRange(prefix, prefix + Character.MAX_VALUE)) {
            for (KeyValue kv : results) {
                BasilLeg leg = genson.deserialize(kv.getStringValue(), BasilLeg.class);
                if (latest == null || leg.getTimestamp() > latest.getTimestamp()) {
                    latest = leg;
                }
            }

            if (latest == null) {
                throw new ChaincodeException("No tracking found for QR: " + qrCode, "QR_NOT_FOUND");
            }

            // Verifica che l'utente sia il proprietario
            if (!isOwner(ctx, qrCode)) {
                throw new ChaincodeException("You don't have the permission to operate this transaction", "PERMISSION_DENIED");
            }

            // Usa i dati della pianta esistente
            Basil basil = latest.getBasil();
            
            // Aggiorna l'ExtraInfo se fornito
            if (!extraInfo.isEmpty()) {
                basil.setExtraInfo(extraInfo);
            }
            
            // USA TIMESTAMP DELLA TRANSAZIONE HYPERLEDGER
            long ts = stub.getTxTimestamp().toEpochMilli();
            
            BasilLeg newLeg = new BasilLeg(ts, gpsPosition, basil);

            String key = "BASIL_" + qrCode + "_" + ts;
            stub.putStringState(key, genson.serialize(newLeg));

            return "Tracking updated for basil with QR: " + qrCode + " at " + gpsPosition +
                   (extraInfo.isEmpty() ? "" : " with info: " + extraInfo);

        } catch (ChaincodeException e) {
            throw e;
        } catch (Exception e) {
            throw new ChaincodeException("Error updating tracking: " + e.getMessage(), "UPDATE_TRACKING_ERROR");
        }
    }

    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public String StopTracking(final Context ctx, final String qrCode) {
        ChaincodeStub stub = ctx.getStub();

        // Controlla se il QR esiste
        try {
            GetActualTracking(ctx, qrCode);
        } catch (ChaincodeException e) {
            throw new ChaincodeException("No plant found for selected QR", "QR_NOT_FOUND");
        }

        // Verifica che l'utente sia il proprietario
        if (!isOwner(ctx, qrCode)) {
            throw new ChaincodeException("You don't have the permission to operate this transaction", "PERMISSION_DENIED");
        }

        String prefix = "BASIL_" + qrCode + "_";
        
        try (QueryResultsIterator<KeyValue> results = stub.getStateByRange(prefix, prefix + Character.MAX_VALUE)) {
            List<String> keysToDelete = new ArrayList<>();
            
            // Raccogli tutte le chiavi da cancellare
            for (KeyValue kv : results) {
                keysToDelete.add(kv.getKey());
            }
            
            // Se non ci sono record, lancia errore specifico
            if (keysToDelete.isEmpty()) {
                throw new ChaincodeException("No plant found for selected QR", "QR_NOT_FOUND");
            }
            
            // Cancella tutti i record
            for (String key : keysToDelete) {
                stub.delState(key);
            }
            
            return "Plant with QR: " + qrCode + " has been stopped and removed from tracking";
            
        } catch (ChaincodeException e) {
            throw e;
        } catch (Exception e) {
            throw new ChaincodeException("Error stopping tracking: " + e.getMessage(), "STOP_TRACKING_ERROR");
        }
    }

    @Transaction(intent = Transaction.TYPE.EVALUATE)
    public String GetActualTracking(final Context ctx, final String qrCode) {
        ChaincodeStub stub = ctx.getStub();

        String prefix = "BASIL_" + qrCode + "_";

        try (QueryResultsIterator<KeyValue> results = stub.getStateByRange(prefix, prefix + Character.MAX_VALUE)) {
            BasilLeg latest = null;

            for (KeyValue kv : results) {
                BasilLeg leg = genson.deserialize(kv.getStringValue(), BasilLeg.class);
                if (latest == null || leg.getTimestamp() > latest.getTimestamp()) {
                    latest = leg;
                }
            }

            if (latest == null) {
                throw new ChaincodeException("No tracking found for QR: " + qrCode, "QR_NOT_FOUND");
            }

            // Formatta l'output in modo più leggibile
            StringBuilder result = new StringBuilder();
            result.append("Current status for plant ").append(qrCode).append(":\n");
            
            String ownerName = latest.getBasil().getOwner().getOrg().equals("Org1MSP") ? 
                              "Pittaluga & fratelli" : "Supermarket";
            
            result.append("- Owner: ").append(ownerName).append("\n");
            result.append("- GPS Position: ").append(latest.getGpsPosition()).append("\n");
            result.append("- Last Update: ").append(latest.getTimestamp()).append("\n");
            result.append("- Extra Info: ").append(latest.getBasil().getExtraInfo().isEmpty() ? 
                  "None" : latest.getBasil().getExtraInfo()).append("\n");

            return result.toString();
        } catch (ChaincodeException e) {
            throw e;
        } catch (Exception e) {
            throw new ChaincodeException("Error getting tracking: " + e.getMessage(), "GET_TRACKING_ERROR");
        }
    }

    @Transaction(intent = Transaction.TYPE.EVALUATE)
    public String GetHistory(final Context ctx, final String qrCode) {
        ChaincodeStub stub = ctx.getStub();

        String prefix = "BASIL_" + qrCode + "_";

        try (QueryResultsIterator<KeyValue> results = stub.getStateByRange(prefix, prefix + Character.MAX_VALUE)) {
            List<BasilLeg> legs = new ArrayList<>();
            for (KeyValue kv : results) {
                BasilLeg leg = genson.deserialize(kv.getStringValue(), BasilLeg.class);
                legs.add(leg);
            }

            if (legs.isEmpty()) {
                throw new ChaincodeException("No tracking found for QR: " + qrCode, "QR_NOT_FOUND");
            }

            // Ordino per timestamp crescente (dal più vecchio al più recente)
            legs.sort((a, b) -> Long.compare(a.getTimestamp(), b.getTimestamp()));

            // Formatta l'output includendo ExtraInfo
            StringBuilder result = new StringBuilder();
            result.append(qrCode).append(":\n");
            
            for (BasilLeg leg : legs) {
                String ownerName = leg.getBasil().getOwner().getOrg().equals("Org1MSP") ? 
                                  "Pittaluga & fratelli" : "Supermarket";
                
                result.append("{")
                      .append("timestamp: ").append(leg.getTimestamp())
                      .append(", gps: ").append(leg.getGpsPosition())
                      .append(", owner: ").append(ownerName);
                
                // Aggiungi ExtraInfo se presente
                if (!leg.getBasil().getExtraInfo().isEmpty()) {
                    result.append(", info: ").append(leg.getBasil().getExtraInfo());
                }
                
                result.append("}\n");
            }

            return result.toString();
        } catch (ChaincodeException e) {
            throw e;
        } catch (Exception e) {
            throw new ChaincodeException("Error getting history: " + e.getMessage(), "GET_HISTORY_ERROR");
        }
    }

    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public String TransferTracking(final Context ctx, final String qrCode, final String newOrgMSP) {
        ChaincodeStub stub = ctx.getStub();

        // Controlla se il QR esiste
        try {
            GetActualTracking(ctx, qrCode);
        } catch (ChaincodeException e) {
            throw e;
        }

        // Verifica che l'utente sia il proprietario
        if (!isOwner(ctx, qrCode)) {
            throw new ChaincodeException("You don't have the permission to operate this transaction", "PERMISSION_DENIED");
        }

        // Trova l'ultimo BasilLeg per ottenere i dati della pianta
        String prefix = "BASIL_" + qrCode + "_";
        BasilLeg latest = null;

        try (QueryResultsIterator<KeyValue> results = stub.getStateByRange(prefix, prefix + Character.MAX_VALUE)) {
            for (KeyValue kv : results) {
                BasilLeg leg = genson.deserialize(kv.getStringValue(), BasilLeg.class);
                if (latest == null || leg.getTimestamp() > latest.getTimestamp()) {
                    latest = leg;
                }
            }

            if (latest == null) {
                throw new ChaincodeException("No tracking found for QR: " + qrCode, "QR_NOT_FOUND");
            }

            // Ottieni le informazioni attuali della pianta
            Basil basil = latest.getBasil();
            
            // Cambia il proprietario
            String currentUser = ctx.getClientIdentity().getId();
            Owner newOwner = new Owner(newOrgMSP, currentUser);
            basil.setOwner(newOwner);
            
            // USA TIMESTAMP DELLA TRANSAZIONE HYPERLEDGER
            long ts = stub.getTxTimestamp().toEpochMilli();
            
            // Crea un nuovo record con il nuovo proprietario
            BasilLeg transferLeg = new BasilLeg(ts, "TRANSFERRED_TO_" + newOrgMSP, basil);

            String key = "BASIL_" + qrCode + "_" + ts;
            stub.putStringState(key, genson.serialize(transferLeg));

            return "Plant with QR: " + qrCode + " transferred to organization: " + newOrgMSP;

        } catch (ChaincodeException e) {
            throw e;
        } catch (Exception e) {
            throw new ChaincodeException("Error transferring tracking: " + e.getMessage(), "TRANSFER_TRACKING_ERROR");
        }
    }

    @Transaction(intent = Transaction.TYPE.EVALUATE)
    public String GetAllAssets(final Context ctx) {
        ChaincodeStub stub = ctx.getStub();

        List<MyAsset> queryResults = new ArrayList<MyAsset>();

        QueryResultsIterator<KeyValue> results = stub.getStateByRange("", "");

        for (KeyValue result: results) {
            MyAsset asset = genson.deserialize(result.getStringValue(), MyAsset.class);
            queryResults.add(asset);
        }

        final String response = genson.serialize(queryResults);

        return response;
    }
}
