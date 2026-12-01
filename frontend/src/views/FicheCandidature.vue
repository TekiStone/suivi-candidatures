<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { api, STATUTS, SECTEURS, nettoyer } from '../api.js'
import Chronologie from '../components/Chronologie.vue'

const props = defineProps({ id: String })
const router = useRouter()
const estNouvelle = computed(() => props.id === 'nouvelle')

const vide = () => ({
  entreprise: '', poste: '', lieu: '', lien: '', source: '', secteur: 'PRIVE',
  dateCandidature: '', dateLimite: '', dateRelance: '', statut: 'A_ENVOYER', notes: ''
})
const contactVide = () => ({ nom: '', fonction: '', email: '', telephone: '', linkedin: '', notes: '', actif: true })

const c = ref(vide())
const contacts = ref([])
const nouveauContact = ref(contactVide())
const enEdition = ref(null)   // id du contact en cours de modification
const brouillon = ref({})     // copie modifiable de ce contact
const erreur = ref('')
const message = ref('')
const compteur = ref(0) // incrémenté pour recharger la chronologie

async function charger() {
  erreur.value = ''
  message.value = ''
  enEdition.value = null
  if (estNouvelle.value) {
    c.value = vide()
    contacts.value = []
    return
  }
  try {
    c.value = await api.candidature(props.id)
    contacts.value = await api.contacts(props.id)
  } catch (e) {
    erreur.value = e.message
  }
}

async function enregistrer() {
  erreur.value = ''
  message.value = ''
  try {
    if (estNouvelle.value) {
      const creee = await api.creer(nettoyer(c.value))
      router.replace(`/candidatures/${creee.id}`)
    } else {
      c.value = await api.modifier(props.id, nettoyer(c.value))
      message.value = 'Enregistré'
      compteur.value++
    }
  } catch (e) {
    erreur.value = e.message
  }
}

async function supprimer() {
  if (!confirm(`Supprimer la candidature ${c.value.entreprise} et ses contacts ?`)) return
  try {
    await api.supprimer(props.id)
    router.push('/')
  } catch (e) {
    erreur.value = e.message
  }
}

async function rechargerContacts() {
  contacts.value = await api.contacts(props.id)
}

async function ajouterContact() {
  try {
    await api.ajouterContact(props.id, nettoyer(nouveauContact.value))
    nouveauContact.value = contactVide()
    await rechargerContacts()
    compteur.value++
  } catch (e) {
    erreur.value = e.message
  }
}

function modifierContact(ct) {
  enEdition.value = ct.id
  brouillon.value = { ...ct }
}

async function enregistrerContact() {
  try {
    await api.modifierContact(enEdition.value, nettoyer(brouillon.value))
    enEdition.value = null
    await rechargerContacts()
    compteur.value++
  } catch (e) {
    erreur.value = e.message
  }
}

async function supprimerContact(ct) {
  if (!confirm(`Supprimer définitivement le contact ${ct.nom} ?\nPour garder sa trace, préfère le passer en inactif.`)) return
  try {
    await api.supprimerContact(ct.id)
    await rechargerContacts()
    compteur.value++
  } catch (e) {
    erreur.value = e.message
  }
}

onMounted(charger)
watch(() => props.id, charger)
</script>

<template>
  <router-link to="/">&larr; Retour à la liste</router-link>
  <h2>{{ estNouvelle ? 'Nouvelle candidature' : `${c.entreprise} : ${c.poste}` }}</h2>
  <p v-if="erreur" class="erreur">{{ erreur }}</p>
  <p v-if="message" class="succes">{{ message }}</p>

  <form class="grille" @submit.prevent="enregistrer">
    <label>Entreprise *<input v-model="c.entreprise" required /></label>
    <label>Poste *<input v-model="c.poste" required /></label>
    <label>Lieu<input v-model="c.lieu" /></label>
    <label>Source<input v-model="c.source" placeholder="Passerelles, candidature directe..." /></label>
    <label class="large">Lien de l'offre
      <input v-model="c.lien" type="url" />
      <a v-if="c.lien" :href="c.lien" target="_blank" rel="noopener">Ouvrir l'offre</a>
    </label>
    <label>Statut
      <select v-model="c.statut">
        <option v-for="(libelle, code) in STATUTS" :key="code" :value="code">{{ libelle }}</option>
      </select>
    </label>
    <label>Secteur
      <select v-model="c.secteur">
        <option v-for="(libelle, code) in SECTEURS" :key="code" :value="code">{{ libelle }}</option>
      </select>
    </label>
    <label>Date d'envoi<input v-model="c.dateCandidature" type="date" /></label>
    <label>Date limite<input v-model="c.dateLimite" type="date" /></label>
    <label>Prochaine relance
      <input v-model="c.dateRelance" type="date" />
      <span class="aide">Calculée automatiquement si vide ou si la date d'envoi change.</span>
    </label>
    <label class="large">Notes<textarea v-model="c.notes" rows="4"></textarea></label>
    <div class="actions large">
      <button type="submit">{{ estNouvelle ? 'Créer' : 'Enregistrer' }}</button>
      <button v-if="!estNouvelle" type="button" class="danger" @click="supprimer">Supprimer</button>
    </div>
  </form>

  <section v-if="!estNouvelle">
    <h3>Contacts</h3>
    <table v-if="contacts.length">
      <thead><tr><th>Nom</th><th>Fonction</th><th>E-mail</th><th>Téléphone</th><th></th></tr></thead>
      <tbody>
        <template v-for="ct in contacts" :key="ct.id">
          <tr v-if="enEdition === ct.id" class="edition">
            <td colspan="5">
              <div class="grille-contact">
                <input v-model="brouillon.nom" placeholder="Nom *" required />
                <input v-model="brouillon.fonction" placeholder="Fonction" />
                <input v-model="brouillon.email" type="email" placeholder="E-mail" />
                <input v-model="brouillon.telephone" placeholder="Téléphone" />
                <input v-model="brouillon.linkedin" placeholder="URL LinkedIn" class="large" />
                <textarea v-model="brouillon.notes" rows="2" placeholder="Notes" class="large"></textarea>
                <label class="case"><input v-model="brouillon.actif" type="checkbox" /> Contact actif</label>
                <div class="actions">
                  <button @click="enregistrerContact">Enregistrer</button>
                  <button class="secondaire" @click="enEdition = null">Annuler</button>
                </div>
              </div>
            </td>
          </tr>
          <tr v-else :class="{ inactif: !ct.actif }">
            <td>
              {{ ct.nom }}
              <span v-if="!ct.actif" class="badge gris">inactif</span>
              <a v-if="ct.linkedin" :href="ct.linkedin" target="_blank" rel="noopener">(LinkedIn)</a>
              <div v-if="ct.notes"><small>{{ ct.notes }}</small></div>
            </td>
            <td>{{ ct.fonction }}</td>
            <td><a v-if="ct.email" :href="`mailto:${ct.email}`">{{ ct.email }}</a></td>
            <td>{{ ct.telephone }}</td>
            <td class="boutons">
              <button class="petit" @click="modifierContact(ct)">Modifier</button>
              <button class="danger petit" @click="supprimerContact(ct)">Supprimer</button>
            </td>
          </tr>
        </template>
      </tbody>
    </table>
    <p v-else>Aucun contact pour le moment.</p>

    <form class="contact" @submit.prevent="ajouterContact">
      <input v-model="nouveauContact.nom" placeholder="Nom *" required />
      <input v-model="nouveauContact.fonction" placeholder="Fonction" />
      <input v-model="nouveauContact.email" type="email" placeholder="E-mail" />
      <input v-model="nouveauContact.telephone" placeholder="Téléphone" />
      <input v-model="nouveauContact.linkedin" placeholder="URL LinkedIn" />
      <button type="submit">Ajouter</button>
    </form>
  </section>

  <Chronologie v-if="!estNouvelle" :candidature-id="id" :contacts="contacts" :rafraichir="compteur" />
</template>
