<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ name: string; size?: number }>()

const paths: Record<string, string> = {
  dashboard:
    '<rect x="3" y="3" width="7" height="9" rx="1.5"/><rect x="14" y="3" width="7" height="5" rx="1.5"/><rect x="14" y="12" width="7" height="9" rx="1.5"/><rect x="3" y="16" width="7" height="5" rx="1.5"/>',
  todo: '<rect x="4" y="4" width="16" height="17" rx="2.5"/><path d="M8.5 10.5l2.2 2.2 4.3-4.3"/><path d="M8.5 16.5h7"/>',
  orders:
    '<path d="M3.5 7.5l8.5-4 8.5 4v9l-8.5 4-8.5-4v-9z"/><path d="M3.5 7.5L12 11.5l8.5-4M12 11.5V21"/>',
  notice:
    '<path d="M4 9.5v5a1.5 1.5 0 0 0 1.5 1.5H8l6.5 4V5.5L8 9.5H5.5A1.5 1.5 0 0 0 4 11z"/><path d="M18 9a4 4 0 0 1 0 6"/>',
  shop:
    '<path d="M3.5 8.5h17l-1.4 10.2a2 2 0 0 1-2 1.8H6.9a2 2 0 0 1-2-1.8L3.5 8.5z"/><path d="M8.5 11V6.5a3.5 3.5 0 0 1 7 0V11"/>',
  cart: '<circle cx="9.5" cy="19" r="1.4"/><circle cx="18" cy="19" r="1.4"/><path d="M2.5 3.5h2.6l2.6 11h11.2l2.1-7.6H7"/>',
  materials:
    '<path d="M20.5 6.5l-8.5-4-8.5 4v11l8.5 4 8.5-4v-11z"/><path d="M12 10.5v11M3.5 6.5l8.5 4 8.5-4"/>',
  packages:
    '<rect x="3.5" y="3.5" width="7" height="7" rx="1.6"/><rect x="13.5" y="3.5" width="7" height="7" rx="1.6"/><rect x="3.5" y="13.5" width="7" height="7" rx="1.6"/><rect x="13.5" y="13.5" width="7" height="7" rx="1.6"/>',
  suppliers:
    '<path d="M2.5 17V8.5h11V17"/><path d="M13.5 11h3.6l3.4 3.4V17h-7"/><circle cx="7" cy="18.5" r="1.8"/><circle cx="17" cy="18.5" r="1.8"/>',
  rating:
    '<path d="M12 3.5l2.7 5.5 6 .9-4.4 4.3 1 6-5.3-2.9-5.3 2.9 1-6L3.3 9.9l6-.9L12 3.5z"/>',
  recon:
    '<path d="M6 3.5h9l4 4v13a1.5 1.5 0 0 1-1.5 1.5h-11A1.5 1.5 0 0 1 5 20.5V5A1.5 1.5 0 0 1 6.5 3.5z"/><path d="M14.5 3.5v4h4M8.5 12h7M8.5 15.5h7M8.5 8.5h2"/>',
  stores:
    '<path d="M3.5 9.5V19a1.5 1.5 0 0 0 1.5 1.5h14a1.5 1.5 0 0 0 1.5-1.5V9.5"/><path d="M2.5 9.5l2-5h15l2 5a3 3 0 0 1-5.7 1.4A3 3 0 0 1 12 11a3 3 0 0 1-3.8-.1A3 3 0 0 1 2.5 9.5z"/><path d="M9.5 20.5v-5h5v5"/>',
  tags: '<path d="M11 3.5H4.5A1 1 0 0 0 3.5 4.5V11l9.5 9.5 7-7L11 3.5z"/><circle cx="7.5" cy="7.5" r="1.3"/>',
  files:
    '<path d="M6 3.5h7l5 5v12a1.5 1.5 0 0 1-1.5 1.5H6A1.5 1.5 0 0 1 4.5 20.5V5A1.5 1.5 0 0 1 6 3.5z"/><path d="M13 3.5v5h5"/>',
  dishes:
    '<path d="M3.5 12a8.5 8.5 0 0 1 17 0z"/><path d="M2.5 15.5h19M5 19h14"/><path d="M12 3.5v2.5"/>',
  menu: '<rect x="3" y="4.5" width="18" height="15" rx="2.5"/><path d="M9.5 4.5v15"/>',
  search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/>',
  bell:
    '<path d="M18 8A6 6 0 1 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>',
  chevron: '<path d="M6 9l6 6 6-6"/>',
  collapse: '<path d="M14.5 6l-6 6 6 6"/>',
  logout: '<path d="M9 4.5H5.5A1.5 1.5 0 0 0 4 6v12a1.5 1.5 0 0 0 1.5 1.5H9"/><path d="M15 8l4 4-4 4M19 12H9"/>',
  user: '<circle cx="12" cy="8" r="3.5"/><path d="M4.5 20a7.5 7.5 0 0 1 15 0"/>'
}

const path = computed(() => paths[props.name] ?? paths.files)
const size = computed(() => props.size ?? 16)
</script>

<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.7"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
    v-html="path"
  />
</template>
