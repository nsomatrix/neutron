import { Metadata } from "next";
import DownloadClient from "./download-client";

export const metadata: Metadata = {
  title: "Download Neutron — Modern Java ME Emulator",
  description:
    "Download Neutron v1.6.0 for Windows, macOS, and Linux. Choose between Express Edition (Full Desktop) and Cloud Edition (VPS & Memory-Constrained).",
};

export default function DownloadPage() {
  return <DownloadClient />;
}
