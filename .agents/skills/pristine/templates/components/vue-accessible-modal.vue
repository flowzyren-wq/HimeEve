<script setup lang="ts">
import { ref, useId, watch } from 'vue';

const props = withDefaults(defineProps<{
  open: boolean;
  title: string;
  description?: string;
  alert?: boolean;
}>(), {
  alert: false,
});

const emit = defineEmits<{ close: [] }>();
const dialogEl = ref<HTMLDialogElement | null>(null);
const titleId = useId();
const descId = useId();

watch(() => props.open, (isOpen) => {
  const el = dialogEl.value;
  if (!el) return;
  if (isOpen && !el.open) el.showModal();
  else if (!isOpen && el.open) el.close();
});

function onBackdropClick(e: MouseEvent) {
  if (!props.alert && e.target === dialogEl.value) {
    emit('close');
  }
}
</script>

<template>
  <dialog
    ref="dialogEl"
    :role="alert ? 'alertdialog' : 'dialog'"
    :aria-labelledby="titleId"
    :aria-describedby="description ? descId : undefined"
    class="pristine-dialog"
    @close="emit('close')"
    @click="onBackdropClick"
  >
    <div class="pristine-dialog__panel">
      <header class="pristine-dialog__header">
        <h2 :id="titleId">{{ title }}</h2>
        <button type="button" aria-label="Close dialog" class="pristine-icon-btn" @click="emit('close')">✕</button>
      </header>
      <p v-if="description" :id="descId" class="pristine-dialog__desc">{{ description }}</p>
      <div class="pristine-dialog__body"><slot /></div>
      <footer v-if="$slots.footer" class="pristine-dialog__footer"><slot name="footer" /></footer>
    </div>
  </dialog>
</template>
