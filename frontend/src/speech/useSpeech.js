import { useCallback, useEffect, useRef, useState } from 'react'

const Recognition = window.SpeechRecognition || window.webkitSpeechRecognition

/**
 * Speech-to-text with the browser's Web Speech API (best in Chrome and Edge).
 * onText receives each finished phrase.
 */
export function useSpeech(onText) {
  const [listening, setListening] = useState(false)
  const [interim, setInterim] = useState('')
  const [error, setError] = useState('')
  const recognition = useRef(null)
  const startedAt = useRef(0)
  const spoken = useRef(0)
  const handler = useRef(onText)
  handler.current = onText

  const stop = useCallback(() => {
    const active = recognition.current
    if (!active) return
    recognition.current = null
    spoken.current += (Date.now() - startedAt.current) / 1000
    active.stop() // pending words still arrive through onresult
    setListening(false)
  }, [])

  const start = useCallback(() => {
    if (!Recognition || recognition.current) return
    const instance = new Recognition()
    instance.continuous = true
    instance.interimResults = true
    instance.lang = 'en-IN'
    instance.onresult = (event) => {
      let pending = ''
      for (let i = event.resultIndex; i < event.results.length; i++) {
        const result = event.results[i]
        if (result.isFinal) handler.current(result[0].transcript.trim())
        else pending += result[0].transcript
      }
      setInterim(pending)
    }
    instance.onerror = (event) => {
      if (event.error === 'no-speech' || event.error === 'aborted') return
      setError(event.error === 'not-allowed'
        ? 'Microphone access was blocked. Allow it in the browser, or type your answer.'
        : `Speech recognition stopped (${event.error}). You can type your answer.`)
      stop()
    }
    // The browser ends recognition after a silence, so restart while active.
    instance.onend = () => {
      setInterim('')
      if (recognition.current === instance) {
        try { instance.start() } catch { stop() }
      }
    }
    setError('')
    try {
      instance.start()
    } catch {
      setError('Could not start the microphone. Please try again.')
      return
    }
    recognition.current = instance
    startedAt.current = Date.now()
    setListening(true)
  }, [stop])

  const reset = useCallback(() => {
    spoken.current = 0
    setInterim('')
  }, [])

  const seconds = () =>
    Math.round(spoken.current + (recognition.current ? (Date.now() - startedAt.current) / 1000 : 0))

  useEffect(() => () => {
    const active = recognition.current
    recognition.current = null
    active?.abort()
  }, [])

  return { supported: Boolean(Recognition), listening, interim, error, start, stop, reset, seconds }
}

export function speak(text) {
  if (!window.speechSynthesis) return
  window.speechSynthesis.cancel()
  const utterance = new SpeechSynthesisUtterance(text)
  utterance.lang = 'en-IN'
  window.speechSynthesis.speak(utterance)
}
