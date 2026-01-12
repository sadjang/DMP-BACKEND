package com.campost.dmp.client.entity;
import com.campost.dmp.client.entity.Client;
import com.campost.dmp.client.entity.ClientDTO;

public class ClientMapper {

    public static ClientDTO toDto(Client client) {
        if (client == null) return null;

        ClientDTO dto = new ClientDTO();
        dto.setId(client.getId());
        dto.setCode(client.getCode());
        dto.setRaisonSociale(client.getRaisonSociale());
        dto.setAdresse(client.getAdresse());
        dto.setEmail(client.getEmail());
        dto.setTel(client.getTel());
        dto.setNif(client.getNif());
        dto.setCompteBancaire(client.getCompteBancaire());
        dto.setStatus(client.isStatus());
        dto.setRemisePct(client.getRemisePct());

        if (client.getTypeClient() != null) {
            dto.setTypeClientId(client.getTypeClient().getId());
            dto.setTypeClientLibelle(client.getTypeClient().getLibelle());
        }

        if (client.getVille() != null) {
            dto.setVilleId(client.getVille().getId());
            dto.setVilleNom(client.getVille().getName());
        }

        if (client.getPays() != null) {
            dto.setPaysId(client.getPays().getId());
            dto.setPaysNom(client.getPays().getNom());
        }

        // login sera ajouté séparément après récupération du Utilisateur
        return dto;
    }
}

