/**
 * ImagingViewerView
 * Presentation layer for the DICOM reports and images consultation (CU-MED-07).
 * Keeps the DOM logic separated from the controller (Humble View, D-030).
 */

const REPORT_STATUS_LABELS = {
  SIGNED: 'Firmado',
  PENDING: 'Pendiente',
  UNAVAILABLE: 'No disponible',
  DRAFT: 'Borrador'
};

const REPORT_STATUS_VARIANTS = {
  SIGNED: 'success',
  PENDING: 'warning',
  UNAVAILABLE: 'danger',
  DRAFT: 'neutral'
};

/**
 * Formats an ISO-8601 date-time into the dd/MM/yyyy HH:mm representation used by the UI.
 * @param {string|Date|null|undefined} value
 * @returns {string}
 */
export function formatDateTime(value) {
  if (value === null || value === undefined || value === '') {
    return '—';
  }
  const date = value instanceof Date ? value : new Date(value);
  if (Number.isNaN(date.getTime())) {
    return String(value);
  }
  const pad = (number) => String(number).padStart(2, '0');
  return `${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()} ` +
    `${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export class ImagingViewerView {
  constructor() {
    this.userNameElem = null;
    this.roleLabelElem = null;
    this.logoutBtn = null;
    this.searchForm = null;
    this.patientIdInput = null;
    this.searchStudiesBtn = null;
    this.searchBtnText = null;
    this.patientIdError = null;
    this.feedbackBanner = null;
    this.feedbackMessage = null;
    this.bannerIcon = null;
    this.studiesSection = null;
    this.studiesTableWrapper = null;
    this.studiesTbody = null;
    this.studiesEmpty = null;
    this.studiesEmptyMessage = null;
    this.studiesCount = null;
    this.detailSection = null;
    this.detailStudyUid = null;
    this.detailPatientId = null;
    this.detailModality = null;
    this.detailSeriesCount = null;
    this.detailReportText = null;
    this.detailSignedBy = null;
    this.detailSignedAt = null;
    this.detailInstanceUrls = null;
    this.detailCloseBtn = null;
    this.dicomPreviewGrid = null;
    this.searchCallback = null;
    this.selectCallback = null;
    this.closeDetailCallback = null;
    this.logoutCallback = null;
  }

  render() {
    this.userNameElem = document.getElementById('imaging-user-name');
    this.roleLabelElem = document.getElementById('imaging-role-label');
    this.logoutBtn = document.getElementById('imaging-logout-btn');
    this.searchForm = document.getElementById('imaging-search-form');
    this.patientIdInput = document.getElementById('patient-id');
    this.searchStudiesBtn = document.getElementById('search-studies-btn');
    this.searchBtnText = document.getElementById('search-btn-text');
    this.patientIdError = document.getElementById('patient-id-error');
    this.feedbackBanner = document.getElementById('feedback-banner');
    this.feedbackMessage = document.getElementById('feedback-message');
    this.bannerIcon = document.getElementById('banner-icon');
    this.studiesSection = document.getElementById('studies-section');
    this.studiesTableWrapper = document.getElementById('studies-table-wrapper');
    this.studiesTbody = document.getElementById('studies-tbody');
    this.studiesEmpty = document.getElementById('studies-empty');
    this.studiesEmptyMessage = document.getElementById('studies-empty-message');
    this.studiesCount = document.getElementById('studies-count');
    this.detailSection = document.getElementById('dicom-detail-section');
    this.detailStudyUid = document.getElementById('detail-study-uid');
    this.detailPatientId = document.getElementById('detail-patient-id');
    this.detailModality = document.getElementById('detail-modality');
    this.detailSeriesCount = document.getElementById('detail-series-count');
    this.detailReportText = document.getElementById('detail-report-text');
    this.detailSignedBy = document.getElementById('detail-signed-by');
    this.detailSignedAt = document.getElementById('detail-signed-at');
    this.detailInstanceUrls = document.getElementById('detail-instance-urls');
    this.detailCloseBtn = document.getElementById('detail-close-btn');
    this.dicomPreviewGrid = document.getElementById('dicom-preview-grid');

    this._bindEvents();
  }

  onSearch(callback) {
    this.searchCallback = callback;
  }

  onSelectStudy(callback) {
    this.selectCallback = callback;
  }

  onCloseDetail(callback) {
    this.closeDetailCallback = callback;
  }

  onLogout(callback) {
    this.logoutCallback = callback;
  }

  setUserHeader(name, role) {
    if (this.userNameElem) {
      this.userNameElem.textContent = name || 'Usuario';
    }
    if (this.roleLabelElem) {
      this.roleLabelElem.textContent = role || '';
    }
  }

  setLoading(loading) {
    const isLoading = Boolean(loading);
    if (this.searchStudiesBtn) {
      this.searchStudiesBtn.disabled = isLoading;
      this.searchStudiesBtn.classList.toggle('loading', isLoading);
    }
    if (this.searchBtnText) {
      this.searchBtnText.textContent = isLoading ? 'Consultando...' : 'Buscar estudios';
    }
  }

  setReadOnly(readOnly) {
    const disabled = Boolean(readOnly);
    if (!this.searchForm) {
      return;
    }
    this.searchForm.querySelectorAll('input, button').forEach((element) => {
      element.disabled = disabled;
    });
  }

  showValidationError(message) {
    if (!this.patientIdError) {
      return;
    }
    this.patientIdError.textContent = message || 'Datos de consulta no válidos.';
    this.patientIdError.hidden = false;
    if (this.patientIdInput) {
      this.patientIdInput.classList.add('is-invalid');
      this.patientIdInput.setAttribute('aria-invalid', 'true');
    }
  }

  clearValidationError() {
    if (this.patientIdError) {
      this.patientIdError.textContent = '';
      this.patientIdError.hidden = true;
    }
    if (this.patientIdInput) {
      this.patientIdInput.classList.remove('is-invalid');
      this.patientIdInput.setAttribute('aria-invalid', 'false');
    }
  }

  showError(message) {
    this._showBanner('error', 'error', message || 'No se ha podido completar la consulta.');
  }

  showSuccess(message) {
    this._showBanner('success', 'check_circle', message || 'Consulta completada.');
  }

  hideBanner() {
    if (this.feedbackBanner) {
      this.feedbackBanner.className = 'feedback-banner';
    }
  }

  /**
   * Renders the studies table (or the empty state) with the report summaries.
   * @param {Array<Object>} studies
   */
  renderStudies(studies) {
    const list = Array.isArray(studies) ? studies : [];

    if (this.studiesTbody) {
      this.studiesTbody.replaceChildren();
      list.forEach((study) => {
        this.studiesTbody.appendChild(this._buildStudyRow(study || {}));
      });
    }

    if (this.studiesCount) {
      this.studiesCount.textContent = `${list.length} ${list.length === 1 ? 'estudio' : 'estudios'}`;
    }
    if (this.studiesTableWrapper) {
      this.studiesTableWrapper.hidden = list.length === 0;
    }
    if (this.studiesEmpty) {
      this.studiesEmpty.hidden = list.length !== 0;
    }
    if (this.studiesEmptyMessage) {
      this.studiesEmptyMessage.textContent = 'Sin estudios';
    }
    if (this.studiesSection) {
      this.studiesSection.hidden = false;
    }
    this.hideDetail();
  }

  /**
   * Renders the DICOM metadata, the report and the WADO references of a study.
   * @param {Object} detail
   */
  renderDicomViewer(detail) {
    const data = detail || {};

    if (this.detailStudyUid) {
      this.detailStudyUid.textContent = data.studyUid || '—';
    }
    if (this.detailPatientId) {
      this.detailPatientId.textContent = data.patientId != null ? String(data.patientId) : '—';
    }
    if (this.detailModality) {
      this.detailModality.textContent = data.modality || '—';
    }
    if (this.detailSeriesCount) {
      const series = Number.isFinite(Number(data.seriesCount)) ? Number(data.seriesCount) : 0;
      this.detailSeriesCount.textContent = `${series} ${series === 1 ? 'serie' : 'series'}`;
    }
    if (this.detailReportText) {
      this.detailReportText.textContent = data.reportText || 'Sin informe disponible para este estudio.';
    }
    if (this.detailSignedBy) {
      this.detailSignedBy.textContent = data.signedBy || 'No firmado';
    }
    if (this.detailSignedAt) {
      this.detailSignedAt.textContent = formatDateTime(data.signedAt);
    }

    this._renderInstanceUrls(data.instanceUrls);
    this._renderPreviewTiles(data.instanceUrls);

    if (this.detailSection) {
      this.detailSection.hidden = false;
    }
  }

  hideDetail() {
    if (this.detailSection) {
      this.detailSection.hidden = true;
    }
  }

  navigateTo(route) {
    if (globalThis.location) {
      globalThis.location.href = route;
    }
  }

  _renderInstanceUrls(instanceUrls) {
    if (!this.detailInstanceUrls) {
      return;
    }
    const urls = Array.isArray(instanceUrls) ? instanceUrls : [];
    this.detailInstanceUrls.replaceChildren();

    if (urls.length === 0) {
      const item = document.createElement('li');
      item.className = 'instance-url-empty';
      item.textContent = 'Sin referencias WADO disponibles.';
      this.detailInstanceUrls.appendChild(item);
      return;
    }

    urls.forEach((url) => {
      const item = document.createElement('li');
      const code = document.createElement('code');
      code.textContent = url;
      item.appendChild(code);
      this.detailInstanceUrls.appendChild(item);
    });
  }

  _renderPreviewTiles(instanceUrls) {
    if (!this.dicomPreviewGrid) {
      return;
    }
    const urls = Array.isArray(instanceUrls) ? instanceUrls : [];
    this.dicomPreviewGrid.replaceChildren();

    if (urls.length === 0) {
      const placeholder = document.createElement('p');
      placeholder.className = 'preview-empty';
      placeholder.textContent =
        'El PACS no ha devuelto imágenes para este estudio.';
      this.dicomPreviewGrid.appendChild(placeholder);
      return;
    }

    urls.forEach((url, index) => {
      const tile = document.createElement('figure');
      tile.className = 'preview-tile';

      const icon = document.createElement('span');
      icon.className = 'material-symbols-outlined preview-icon';
      icon.setAttribute('aria-hidden', 'true');
      icon.textContent = 'image';

      const caption = document.createElement('figcaption');
      caption.className = 'preview-caption';
      caption.textContent = `Instancia ${index + 1}`;

      const reference = document.createElement('code');
      reference.className = 'preview-reference';
      reference.textContent = url;

      tile.appendChild(icon);
      tile.appendChild(caption);
      tile.appendChild(reference);
      this.dicomPreviewGrid.appendChild(tile);
    });
  }

  _buildStudyRow(study) {
    const row = document.createElement('tr');

    row.appendChild(this._textCell(formatDateTime(study.studyDate)));
    row.appendChild(this._textCell(study.testTypeName || 'Prueba sin denominación'));

    const statusCell = document.createElement('td');
    statusCell.appendChild(this._statusBadge(study.reportStatus));
    row.appendChild(statusCell);

    const imageCount = Number.isFinite(Number(study.dicomImageCount))
      ? Number(study.dicomImageCount)
      : 0;
    row.appendChild(this._textCell(String(imageCount)));

    const actionsCell = document.createElement('td');
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'btn-secondary table-action';
    button.textContent = 'Ver estudio';
    button.setAttribute('aria-label', `Ver estudio ${study.studyUid || ''}`.trim());
    button.addEventListener('click', () => {
      if (typeof this.selectCallback === 'function') {
        this.selectCallback(study.studyUid);
      }
    });
    actionsCell.appendChild(button);
    row.appendChild(actionsCell);

    return row;
  }

  _textCell(text) {
    const cell = document.createElement('td');
    cell.textContent = text;
    return cell;
  }

  _statusBadge(status) {
    const normalized = String(status ?? '').trim().toUpperCase();
    const badge = document.createElement('span');
    badge.className = `status-pill ${REPORT_STATUS_VARIANTS[normalized] || 'neutral'}`;
    badge.textContent = REPORT_STATUS_LABELS[normalized] || normalized || 'Sin informe';
    return badge;
  }

  _showBanner(variant, icon, message) {
    if (this.feedbackBanner) {
      this.feedbackBanner.className = `feedback-banner ${variant} visible`;
    }
    if (this.bannerIcon) {
      this.bannerIcon.textContent = icon;
    }
    if (this.feedbackMessage) {
      this.feedbackMessage.textContent = message;
    }
  }

  _bindEvents() {
    if (this.logoutBtn) {
      this.logoutBtn.addEventListener('click', () => {
        if (typeof this.logoutCallback === 'function') {
          this.logoutCallback();
        }
      });
    }

    if (this.detailCloseBtn) {
      this.detailCloseBtn.addEventListener('click', () => {
        if (typeof this.closeDetailCallback === 'function') {
          this.closeDetailCallback();
        }
      });
    }

    if (this.searchForm) {
      this.searchForm.addEventListener('submit', (event) => {
        event.preventDefault();
        if (typeof this.searchCallback === 'function') {
          this.searchCallback(this.patientIdInput?.value ?? '');
        }
      });
    }
  }
}
