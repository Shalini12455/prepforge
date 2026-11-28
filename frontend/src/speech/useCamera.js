import { useCallback, useEffect, useRef, useState } from 'react'

/** Camera preview and local-only recording. Video never leaves the browser. */
export function useCamera(enabled) {
  const videoRef = useRef(null)
  const stream = useRef(null)
  const recorder = useRef(null)
  const [error, setError] = useState('')
  const [ready, setReady] = useState(false)
  const [playback, setPlayback] = useState('')

  useEffect(() => {
    if (!enabled) return
    let cancelled = false
    async function open() {
      try {
        const media = await navigator.mediaDevices.getUserMedia({ video: true, audio: true })
        if (cancelled) return media.getTracks().forEach((t) => t.stop())
        stream.current = media
        if (videoRef.current) videoRef.current.srcObject = media
        setReady(true)
      } catch {
        if (!cancelled) setError('Camera is unavailable or blocked. You can continue without video.')
      }
    }
    open()
    return () => {
      cancelled = true
      if (recorder.current?.state === 'recording') recorder.current.stop()
      stream.current?.getTracks().forEach((t) => t.stop())
      stream.current = null
      setReady(false)
    }
  }, [enabled])

  // Free the previous recording when it is replaced.
  useEffect(() => () => { if (playback) URL.revokeObjectURL(playback) }, [playback])

  const record = useCallback(() => {
    if (!stream.current || !window.MediaRecorder || recorder.current?.state === 'recording') return
    const chunks = []
    const instance = new MediaRecorder(stream.current)
    instance.ondataavailable = (e) => chunks.push(e.data)
    instance.onstop = () => {
      if (stream.current) setPlayback(URL.createObjectURL(new Blob(chunks, { type: instance.mimeType })))
    }
    instance.start()
    recorder.current = instance
  }, [])

  const stopRecording = useCallback(() => {
    if (recorder.current?.state === 'recording') recorder.current.stop()
  }, [])

  const clear = useCallback(() => setPlayback(''), [])

  return { videoRef, ready, error, playback, record, stopRecording, clear }
}
