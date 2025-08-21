{{- define "fraud-detector.fullname" -}}
{{- printf "%s-%s" .Release.Name "fraud-detector" | trunc 63 | trimSuffix "-" -}}
{{- end -}}
