import { useEffect, useState } from "react";
import { QRCodeSVG } from "qrcode.react";

export function AndroidDownload() {
  const [url, setUrl] = useState("");
  useEffect(() => {
    fetch("/api/android").then(r => r.json()).then(data => {
      if (data.download === "/android/foodexpress.apk") setUrl(location.origin + data.download);
    }).catch(() => {});
  }, []);
  if (!url) return null;
  return <aside style={{display:"flex", gap:16, alignItems:"center", flexWrap:"wrap", padding:"6px 14px",
      borderRadius:16, background:"#fff",color:"#25211d",marginBlock:"0 16px"}}>
    <QRCodeSVG value={url} size={104} marginSize={4} title="Descargar APK de FoodExpress" />
    <div><strong>FoodExpress para Android</strong>
      <p>Escanea el QR o descarga la aplicación para Android.</p>
      <a style={{color:"inherit",textDecoration:"underline",fontWeight:700}} href={url} download>Descargar APK</a>
      <button style={{marginLeft:12}} onClick={async e => {
        const button = e.currentTarget;
        try {await navigator.clipboard.writeText(url); button.innerText = "Enlace copiado";}
        catch {window.prompt("Copia este enlace", url);}
      }}>Copiar enlace</button>
    </div>
  </aside>;
}
