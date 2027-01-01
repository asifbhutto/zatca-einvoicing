import { Scanner } from '@yudiel/react-qr-scanner'

interface Props {
  onScan: (result: string) => void
  paused?: boolean
}

export default function QrScanner({ onScan, paused = false }: Props) {
  return (
    <div className="rounded-2xl overflow-hidden bg-black aspect-square">
      <Scanner
        onScan={(results) => {
          if (results && results.length > 0) {
            onScan(results[0].rawValue)
          }
        }}
        paused={paused}
        constraints={{ facingMode: 'environment' }}
        styles={{ container: { width: '100%', height: '100%' } }}
      />
    </div>
  )
}
