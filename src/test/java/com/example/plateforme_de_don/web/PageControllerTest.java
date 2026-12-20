package com.example.plateforme_de_don.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.plateforme_de_don.dto.AnnonceInput;
import com.example.plateforme_de_don.model.EtatObjet;
import com.example.plateforme_de_don.model.ModeLivraison;
import com.example.plateforme_de_don.model.Utilisateur;
import com.example.plateforme_de_don.repository.UtilisateurRepository;
import com.example.plateforme_de_don.service.AnnonceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PageControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UtilisateurRepository utilisateurs;

    @Autowired
    AnnonceService annonces;

    @Autowired
    PasswordEncoder encodeurMotsDePasse;

    private Utilisateur creeUtilisateur(String email, String pseudo) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setEmail(email);
        utilisateur.setMotDePasse(encodeurMotsDePasse.encode("motdepasse"));
        utilisateur.setPseudo(pseudo);
        return utilisateurs.save(utilisateur);
    }

    private Long creeAnnonce(Utilisateur donneur, String titre) {
        return annonces.cree(donneur, new AnnonceInput(titre, "description",
                EtatObjet.BON_ETAT, ModeLivraison.ENVOI, "Paris", null)).getId();
    }

    @Test
    void accueilEtDetailAnnonceSontPublics() throws Exception {
        Utilisateur alice = creeUtilisateur("alice@test.fr", "alice");
        Long id = creeAnnonce(alice, "Vélo de ville");

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vélo de ville")));

        mockMvc.perform(get("/annonce/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers
                        .containsString("description")));
    }

    @Test
    void inscriptionDepuisLeFormulaireWeb() throws Exception {
        mockMvc.perform(get("/inscription"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/inscription")
                        .param("email", "web@test.fr")
                        .param("pseudo", "web")
                        .param("motDePasse", "motdepasse"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        mockMvc.perform(post("/inscription")
                        .param("email", "web@test.fr")
                        .param("pseudo", "web2")
                        .param("motDePasse", "motdepasse"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscription?erreur=email"));
    }

    @Test
    void publicationFavoriEtMessageDepuisLesPages() throws Exception {
        Utilisateur alice = creeUtilisateur("alice@test.fr", "alice");
        Utilisateur bob = creeUtilisateur("bob@test.fr", "bob");

        mockMvc.perform(post("/publier").with(httpBasic("bob@test.fr", "motdepasse"))
                        .param("titre", "Table basse")
                        .param("description", "Bon état")
                        .param("etat", "BON_ETAT")
                        .param("modeLivraison", "MAIN_PROPRE")
                        .param("zoneGeographique", "Lyon")
                        .param("motCles", "table, salon"))
                .andExpect(status().is3xxRedirection());

        Long id = annonces.liste(org.springframework.data.domain.PageRequest.of(0, 10))
                .filter(annonce -> "Table basse".equals(annonce.getTitre())).toList()
                .get(0).getId();

        mockMvc.perform(post("/annonce/{id}/favori", id)
                        .with(httpBasic("bob@test.fr", "motdepasse")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/annonce/" + id));

        mockMvc.perform(get("/mes-favoris").with(httpBasic("bob@test.fr", "motdepasse")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Table basse")));

        mockMvc.perform(post("/annonce/{id}/message", id)
                        .with(httpBasic("alice@test.fr", "motdepasse"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("contenu", "Bonjour, je suis interesse"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/mes-messages").with(httpBasic("alice@test.fr", "motdepasse")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers
                        .containsString("Bonjour, je suis interesse")));
    }

    @Test
    void pagesPersonnellesExigentUneAuthentification() throws Exception {
        mockMvc.perform(get("/mes-favoris"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/mes-lots"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/mes-messages"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/mes-recherches"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/publier"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void connexionDepuisLaPageDediee() throws Exception {
        // Sans authentification, la page renvoie un défi HTTP Basic qui déclenche
        // la popup du navigateur.
        mockMvc.perform(get("/connexion"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate",
                        org.hamcrest.Matchers.containsString("Basic")));

        // Une fois identifié, la requête rejouée est redirigée vers l'accueil.
        creeUtilisateur("connex@test.fr", "connex");
        mockMvc.perform(get("/connexion").with(httpBasic("connex@test.fr", "motdepasse")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void identifiantsInvalidesNinterdisentPasLesPagesPubliques() throws Exception {
        Utilisateur alice = creeUtilisateur("cache@test.fr", "cache");
        creeAnnonce(alice, "Commode ancienne");

        mockMvc.perform(get("/").with(httpBasic("cache@test.fr", "mauvaismdp")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/inscription").with(httpBasic("cache@test.fr", "mauvaismdp")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/annonce/{id}", 9999).with(httpBasic("cache@test.fr", "mauvaismdp")))
                .andExpect(status().isNotFound());
    }

    @Test
    void navigationMasqueePourVisiteurNonConnecte() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("/publier"))))
                .andExpect(content().string(org.hamcrest.Matchers
                        .containsString("/connexion")))
                .andExpect(content().string(org.hamcrest.Matchers
                        .containsString("/inscription")));

        creeUtilisateur("nav@test.fr", "nav");
        mockMvc.perform(get("/").with(httpBasic("nav@test.fr", "motdepasse")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers
                        .containsString("/publier")));
    }

    @Test
    void creationDunLotDepuisLaPage() throws Exception {
        Utilisateur carole = creeUtilisateur("carole@test.fr", "carole");
        Long chaise = creeAnnonce(carole, "Chaise pliante");
        Long tabouret = creeAnnonce(carole, "Tabouret");

        mockMvc.perform(get("/mes-lots").with(httpBasic("carole@test.fr", "motdepasse")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tabouret")));

        mockMvc.perform(post("/mes-lots").with(httpBasic("carole@test.fr", "motdepasse"))
                        .param("nom", "Lot cuisine")
                        .param("annonceIds", chaise.toString(), tabouret.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mes-lots"));

        mockMvc.perform(get("/mes-lots").with(httpBasic("carole@test.fr", "motdepasse")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lot cuisine")));

        mockMvc.perform(post("/mes-lots").with(httpBasic("carole@test.fr", "motdepasse"))
                        .param("nom", "Lot vide"))
                .andExpect(redirectedUrl("/mes-lots?erreur"));
    }

    @Test
    void sauvegardeDuneRechercheDepuisLaPage() throws Exception {
        creeUtilisateur("david@test.fr", "david");

        mockMvc.perform(post("/mes-recherches").with(httpBasic("david@test.fr", "motdepasse"))
                        .param("nom", "Meubles a Lyon")
                        .param("zone", "Lyon")
                        .param("motCle", "")
                        .param("etat", "")
                        .param("mode", "MAIN_PROPRE")
                        .param("notifications", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mes-recherches"));

        mockMvc.perform(get("/mes-recherches").with(httpBasic("david@test.fr", "motdepasse")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Meubles a Lyon")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("zone=Lyon")));
    }
}
