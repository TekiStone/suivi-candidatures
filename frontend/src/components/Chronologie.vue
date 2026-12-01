<script setup>
import { ref, watch, onMounted } from 'vue'
import { api, TYPES_EVENEMENT, formatDate, aujourdhui } from '../api.js'

const props = defineProps({
  candidatureId: { type: String, required: true },
  contacts: { type: Array, default: () => [] },
  rafraichir: { type: Number, default: 0 }
})

const vide = () => ({ date: aujourdhui(), type: 'MAIL', contactId: '', description: '' })
const evenements = ref([])
const saisie = ref(vide())
const erreur = ref('')

async function charger() {
  try {
    erreur.value = ''
    evenements.value = await api.evenements(props.candidatureId)
  } catch (e) {
    erreur.value = e.message
  }
}

async function ajouter() {
  try {
    const { contactId, description, ...reste } = saisie.value
    await api.ajouterEvenement(props.candidatureId, {
      ...reste,
      description: description || null,
      contactId: contactId || null
    })
    saisie.value = vide()
    await charger()
  } catch (e) {
    erreur.value = e.message
  }
}

async function supprimer(ev) {
  if (!confirm('Supprimer cet événement de la chronologie ?')) return
  try {
    await api.supprimerEvenement(ev.id)
    await charger()
  } catch (e) {
    erreur.value = e.message
  }
}

onMounted(charger)
watch(() => [props.candidatureId, props.rafraichir], charger)
</script>

<template>
  <section class="chronologie">
    <h3>Chronologie</h3>
    <p v-if="erreur" class="erreur">{{ erreur }}</p>

    <form class="ajout-evenement" @submit.prevent="ajouter">
      <input v-model="saisie.date" type="date" required />
      <select v-model="saisie.type">
        <option v-for="(t, code) in TYPES_EVENEMENT" :key="code" :value="code">{{ t.icone }} {{ t.libelle }}</option>
      </select>
      <select v-model="saisie.contactId">
        <option value="">Aucun contact</option>
        <option v-for="ct in contacts" :key="ct.id" :value="ct.id">
          {{ ct.nom }}{{ ct.actif ? '' : ' (inactif)' }}
        </option>
      </select>
      <input v-model="saisie.description" class="description" placeholder="Description (ex. : relance par mail, réponse négative...)" />
      <button type="submit">Ajouter</button>
    </form>

    <ol v-if="evenements.length" class="frise">
      <li v-for="ev in evenements" :key="ev.id" :class="{ auto: ev.automatique }">
        <div class="date">{{ formatDate(ev.date) }}</div>
        <div>
          <span class="type">{{ TYPES_EVENEMENT[ev.type]?.icone }} {{ TYPES_EVENEMENT[ev.type]?.libelle || ev.type }}</span>
          <span v-if="ev.contactNom" class="contact">· {{ ev.contactNom }}</span>
          <span v-if="ev.automatique" class="badge gris">auto</span>
          <div v-if="ev.description" class="texte">{{ ev.description }}</div>
        </div>
        <button class="danger petit" title="Supprimer" @click="supprimer(ev)">✕</button>
      </li>
    </ol>
    <p v-else>Aucun événement pour le moment.</p>
  </section>
</template>
