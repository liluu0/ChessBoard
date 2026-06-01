<script setup>
const props = defineProps({
  board: { type: Array, required: true },
  recommendedRow: { type: Number, default: null },
  recommendedCol: { type: Number, default: null },
  disabled: { type: Boolean, default: false }
});

const emit = defineEmits(["place"]);

function onCellClick(row, col) {
  if (props.disabled) return;
  emit("place", { row, col });
}
</script>

<template>
  <div class="board">
    <div v-for="(row, rIdx) in board" :key="rIdx" class="board-row">
      <button
        v-for="(cell, cIdx) in row"
        :key="`${rIdx}-${cIdx}`"
        class="cell"
        :class="{ recommended: cell === null && rIdx === recommendedRow && cIdx === recommendedCol }"
        :disabled="disabled"
        @click="onCellClick(rIdx, cIdx)"
      >
        <span v-if="cell === 'BLACK'" class="stone black"></span>
        <span v-else-if="cell === 'WHITE'" class="stone white"></span>
        <span
          v-else-if="rIdx === recommendedRow && cIdx === recommendedCol"
          class="recommended-dot"
        ></span>
      </button>
    </div>
  </div>
</template>
