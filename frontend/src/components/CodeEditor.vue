<template>
  <div class="code-editor-wrap" :style="{ minHeight: height }">
    <div ref="host" class="code-editor-host"></div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { EditorState, Compartment } from '@codemirror/state'
import { EditorView, basicSetup } from 'codemirror'
import { java } from '@codemirror/lang-java'
import { python } from '@codemirror/lang-python'
import { oneDark } from '@codemirror/theme-one-dark'

const props = defineProps({
  modelValue: { type: String, default: '' },
  language: { type: String, default: 'java' },
  readonly: { type: Boolean, default: false },
  height: { type: String, default: '360px' },
  dark: { type: Boolean, default: true }
})

const emit = defineEmits(['update:modelValue'])

const host = ref(null)
let view = null
const langConf = new Compartment()
const readOnlyConf = new Compartment()

function getLangExt(lang) {
  if ((lang || '').toLowerCase().startsWith('py')) return python()
  return java()
}

onMounted(() => {
  const extensions = [
    basicSetup,
    langConf.of(getLangExt(props.language)),
    readOnlyConf.of(EditorState.readOnly.of(props.readonly)),
    EditorView.updateListener.of((update) => {
      if (update.docChanged) {
        emit('update:modelValue', update.state.doc.toString())
      }
    }),
    EditorView.theme({
      '&': { fontSize: '13.5px', minHeight: props.height, maxHeight: '520px' },
      '.cm-scroller': { overflow: 'auto', fontFamily: 'Consolas, Monaco, "Fira Code", monospace' }
    })
  ]
  if (props.dark) extensions.push(oneDark)

  view = new EditorView({
    state: EditorState.create({
      doc: props.modelValue || '',
      extensions
    }),
    parent: host.value
  })
})

watch(() => props.modelValue, (val) => {
  if (!view) return
  const current = view.state.doc.toString()
  if (val !== current) {
    view.dispatch({ changes: { from: 0, to: current.length, insert: val || '' } })
  }
})

watch(() => props.language, (lang) => {
  if (!view) return
  view.dispatch({ effects: langConf.reconfigure(getLangExt(lang)) })
})

watch(() => props.readonly, (ro) => {
  if (!view) return
  view.dispatch({ effects: readOnlyConf.reconfigure(EditorState.readOnly.of(ro)) })
})

onBeforeUnmount(() => {
  view?.destroy()
  view = null
})
</script>

<style scoped>
.code-editor-wrap {
  border: 1px solid #d9e1ef;
  border-radius: 10px;
  overflow: hidden;
  background: #282c34;
}
.code-editor-host {
  width: 100%;
}
</style>
