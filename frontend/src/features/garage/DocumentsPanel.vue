<script setup lang="ts">
import AppCard from '@/components/ui/AppCard.vue';
import AppIcon from '@/components/ui/AppIcon.vue';
import { downloadFile } from '@/features/files/fileAccess';
import { t } from '@/i18n';
import type { StoredFile } from '@/services/api/filesApi';
import { garageApi, type VehicleCard, type VehicleDocument } from '@/services/api/garageApi';
import { useToastStore } from '@/stores/toast';
import { formatDate } from '@/utils/format';
import { today, type GarageDialog } from './garageDialogs';
import { documentLabel, LEVEL_ICONS } from './garageLabels';
import { usePanelData } from '@/composables/usePanelData';

/** Liste des documents d'un véhicule : clic pour modifier, bouton pour télécharger. */
const props = defineProps<{ vehicle: VehicleCard; revision: number }>();
const emit = defineEmits<{ open: [dialog: GarageDialog] }>();

const toast = useToastStore();

const { data: documents, failed } = usePanelData(
  () => garageApi.documents(props.vehicle.id, today()),
  () => [props.revision, props.vehicle.id],
);

const detailsOf = (document: VehicleDocument): string =>
  [
    document.title ? documentLabel(document.kind) : null,
    document.issuedOn && t('garage.documents.issued', { date: formatDate(document.issuedOn) }),
    document.expiresOn &&
      `${document.state ? `${LEVEL_ICONS[document.state.level]} ` : ''}${t(
        'garage.documents.expires',
        { date: formatDate(document.expiresOn) },
      )}`,
    document.files.length ? null : t('garage.documents.noFile'),
  ]
    .filter(Boolean)
    .join(' · ');

/** Un document peut avoir plusieurs pages : tous ses fichiers sont enregistrés. */
async function download(files: readonly StoredFile[]): Promise<void> {
  try {
    for (const file of files) await downloadFile(file);
  } catch {
    toast.notify(t('files.unavailable'));
  }
}
</script>

<template>
  <div v-if="failed" class="box empty" role="alert">{{ t('garage.loadError') }}</div>
  <AppCard v-else-if="documents" :title="t('garage.tabs.documents')">
    <div v-for="document in documents" :key="document.id" class="line">
      <button
        type="button"
        class="documents__open"
        @click="emit('open', { kind: 'document', vehicle, document })"
      >
        <b>{{ documentLabel(document.kind, document.title) }}</b>
        <small>{{ detailsOf(document) }}</small>
      </button>
      <button
        v-if="document.files.length"
        type="button"
        class="documents__download"
        :aria-label="t('files.download', { name: documentLabel(document.kind, document.title) })"
        @click="download(document.files)"
      >
        <AppIcon name="download" :size="16" />
        <span
          >{{ t('garage.documents.download')
          }}{{ document.files.length > 1 ? ` (${document.files.length})` : '' }}</span
        >
      </button>
    </div>
    <p v-if="!documents.length" class="empty">{{ t('garage.documents.empty') }}</p>
  </AppCard>
</template>

<style scoped lang="scss">
@use '@/styles/abstracts' as *;

.documents__open {
  display: grid;
  flex: 1;
  gap: $space-2;
  min-width: 0;
  padding: 0;
  text-align: left;
  background: none;
  border: 0;

  &:hover b {
    color: var(--color-primary-light);
  }
}

.documents__download {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: $space-8;

  @include below($breakpoint-mobile) {
    span {
      display: none;
    }
  }
}
</style>
