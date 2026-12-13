<script setup lang="ts">
import type { WeatherIconKind } from './weatherCodes';

withDefaults(
  defineProps<{
    kind: WeatherIconKind;
    size?: number;
    title?: string;
  }>(),
  { size: 24, title: undefined },
);

const CLOUD_LOW = 'M6.5 14h11a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.5 1.6A3.2 3.2 0 0 0 6.5 14z';
</script>

<template>
  <svg viewBox="0 0 24 24" :width="size" :height="size" :aria-label="title" role="img">
    <template v-if="kind === 'sun'">
      <circle cx="12" cy="12" r="4.5" />
      <path
        d="M12 1.5v2.5M12 20v2.5M3.6 3.6l1.8 1.8M18.6 18.6l1.8 1.8M1.5 12H4M20 12h2.5M3.6 20.4l1.8-1.8M18.6 5.4l1.8-1.8"
      />
    </template>
    <path v-else-if="kind === 'moon'" d="M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5z" />
    <template v-else-if="kind === 'partly'">
      <path d="M8 3v1.5M3.5 8H2M4.3 4.3l1 1M12.7 4.3l-1 1" />
      <path d="M5.5 10.5a3.5 3.5 0 0 1 6.4-2.3" />
      <path d="M7 20h10a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.4 1.6A3.2 3.2 0 0 0 7 20z" />
    </template>
    <path
      v-else-if="kind === 'cloud'"
      d="M6.5 19h11a4.5 4.5 0 0 0 0-9 6 6 0 0 0-11.5 1.8A3.6 3.6 0 0 0 6.5 19z"
    />
    <template v-else-if="kind === 'fog'">
      <path :d="CLOUD_LOW" />
      <path d="M4 17.5h16M6 21h12" />
    </template>
    <template v-else-if="kind === 'rain'">
      <path d="M6.5 15h11a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.5 1.6A3.2 3.2 0 0 0 6.5 15z" />
      <path d="M8 18l-1 3M12 18l-1 3M16 18l-1 3" />
    </template>
    <template v-else-if="kind === 'snow'">
      <path :d="CLOUD_LOW" />
      <path d="M8 18h.01M12 17h.01M16 18h.01M10 21h.01M14 21h.01" stroke-width="2.4" />
    </template>
    <template v-else>
      <path :d="CLOUD_LOW" />
      <path d="M13 14l-3 4h4l-3 4" />
    </template>
  </svg>
</template>
