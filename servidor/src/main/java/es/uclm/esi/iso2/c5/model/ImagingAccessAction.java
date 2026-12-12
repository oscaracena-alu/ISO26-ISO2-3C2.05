package es.uclm.esi.iso2.c5.model;

/**
 * Tipo de acceso clínico registrado al consultar informes e imágenes DICOM (CU-MED-07, RNF-06).
 */
public enum ImagingAccessAction {

    /** Consulta del listado de estudios e informes de un paciente. */
    LIST_STUDIES,

    /** Consulta del detalle DICOM/WADO de un estudio concreto. */
    VIEW_DICOM
}
