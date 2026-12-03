
import { describe, it, beforeEach, afterEach } from 'node:test';
import assert from 'node:assert/strict';
import { PatientView } from '../../main/resources/static/js/views/PatientView.js';

// Elemento DOM simulado para ejecutar los tests sin navegador.
function createElement() {
    const classes = new Set();
    const attributes = {};

    return {
        value: '',
        textContent: '',
        hidden: false,
        disabled: false,
        open: false,
        listeners: {},
        attributes,

        classList: {
            add: (...names) => names.forEach(name => classes.add(name)),
            remove: (...names) => names.forEach(name => classes.delete(name)),
            contains: name => classes.has(name),
            toggle: (name, force) => {
                if (force === undefined) {
                    force = !classes.has(name);
                }
                if (force) classes.add(name);
                else classes.delete(name);
                return force;
            }
        },

        setAttribute(name, value) {
            attributes[name] = value;
        },

        removeAttribute(name) {
            delete attributes[name];
        },

        getAttribute(name) {
            return attributes[name];
        },

        addEventListener(event, callback) {
            this.listeners[event] = callback;
        },

        showModal() {
            this.open = true;
        },

        close() {
            this.open = false;
        },

        reset() {
            this.value = '';
        }
    };
}

const elementIds = [
    'patient-dialog',
    'new-patient-btn',
    'close-patient-dialog-btn',
    'patient-form',
    'dni',
    'sip',
    'first-name',
    'last-name',
    'birth-date',
    'gender',
    'phone',
    'email',
    'address',
    'register-patient-btn',
    'submit-btn-text',
    'clear-form-btn',
    'feedback-banner',
    'feedback-message',
    'dni-error',
    'sip-error',
    'first-name-error',
    'last-name-error',
    'birth-date-error',
    'gender-error',
    'email-error'
];

let elements;
let view;
let previousDocument;

function yesterday() {
    const date = new Date();
    date.setDate(date.getDate() - 1);
    return formatDate(date);
}

function tomorrow() {
    const date = new Date();
    date.setDate(date.getDate() + 1);
    return formatDate(date);
}

function formatDate(date) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');

    return `${year}-${month}-${day}`;
}

function fillValidForm() {
    elements.get('dni').value = '12345678Z';
    elements.get('sip').value = '123456789';
    elements.get('first-name').value = 'Ana';
    elements.get('last-name').value = 'García';
    elements.get('birth-date').value = yesterday();
    elements.get('gender').value = 'FEMALE';
    elements.get('phone').value = '600123456';
    elements.get('email').value = 'ana@example.com';
    elements.get('address').value = 'Calle Mayor 1';
}

describe('PatientView', () => {

    beforeEach(() => {
        previousDocument = globalThis.document;

        elements = new Map(
            elementIds.map(id => [id, createElement()])
        );

        elements.get('patient-form').reset = () => {
            [
                'dni', 'sip', 'first-name', 'last-name',
                'birth-date', 'gender', 'phone', 'email', 'address'
            ].forEach(id => {
                elements.get(id).value = '';
            });
        };

        globalThis.document = {
            getElementById(id) {
                return elements.get(id) || null;
            }
        };

        view = new PatientView();
        view.render();
    });

    afterEach(() => {
        if (previousDocument === undefined) {
            delete globalThis.document;
        } else {
            globalThis.document = previousDocument;
        }
    });

    describe('Diálogo de registro', () => {

        it('debe abrir el diálogo', () => {
            view.openDialog();

            assert.equal(elements.get('patient-dialog').open, true);
        });

        it('debe cerrar el diálogo', () => {
            view.openDialog();
            view.closeDialog();

            assert.equal(elements.get('patient-dialog').open, false);
        });

        it('no debe intentar abrir un diálogo que ya está abierto', () => {
            view.openDialog();
            view.openDialog();

            assert.equal(elements.get('patient-dialog').open, true);
        });
    });

    describe('Recogida de datos', () => {

        it('debe recoger los datos del formulario', () => {
            fillValidForm();

            const data = view._collectFormData();

            assert.equal(data.dni, '12345678Z');
            assert.equal(data.sip, '123456789');
            assert.equal(data.firstName, 'Ana');
            assert.equal(data.lastName, 'García');
            assert.equal(data.birthDate, yesterday());
            assert.equal(data.gender, 'FEMALE');
            assert.equal(data.email, 'ana@example.com');
        });

        it('debe eliminar espacios sobrantes y normalizar el DNI a mayúsculas', () => {
            fillValidForm();
            elements.get('first-name').value = '  Ana  ';
            elements.get('dni').value = ' 12345678z ';

            const data = view._collectFormData();

            assert.equal(data.firstName, 'Ana');
            assert.equal(data.dni, '12345678Z');
        });
    });

    describe('Validación del formulario', () => {

        it('debe aceptar datos válidos', () => {
            fillValidForm();

            const data = view._collectFormData();

            assert.equal(view._validateForm(data), true);
        });

        it('debe rechazar un DNI con formato incorrecto', () => {
            fillValidForm();
            elements.get('dni').value = '1234567A';

            const data = view._collectFormData();

            assert.equal(view._validateForm(data), false);
        });

        it('debe rechazar campos obligatorios vacíos', () => {
            const data = view._collectFormData();

            assert.equal(view._validateForm(data), false);
        });

        it('debe rechazar una fecha de nacimiento de hoy', () => {
            fillValidForm();
            elements.get('birth-date').value = view._getTodayDate();

            const data = view._collectFormData();

            assert.equal(view._validateForm(data), false);
        });

        it('debe rechazar una fecha de nacimiento futura', () => {
            fillValidForm();
            elements.get('birth-date').value = tomorrow();

            const data = view._collectFormData();

            assert.equal(view._validateForm(data), false);
        });

        it('debe aceptar una fecha de nacimiento pasada', () => {
            fillValidForm();
            elements.get('birth-date').value = yesterday();

            const data = view._collectFormData();

            assert.equal(view._validateForm(data), true);
        });

        it('debe rechazar un género no permitido', () => {
            fillValidForm();
            elements.get('gender').value = 'INVALID';

            const data = view._collectFormData();

            assert.equal(view._validateForm(data), false);
        });

        it('debe aceptar los géneros permitidos', () => {
            fillValidForm();

            for (const gender of ['FEMALE', 'MALE', 'OTHER']) {
                elements.get('gender').value = gender;

                const data = view._collectFormData();

                assert.equal(view._validateForm(data), true);
            }
        });

        it('debe permitir un email vacío', () => {
            fillValidForm();
            elements.get('email').value = '';

            const data = view._collectFormData();

            assert.equal(view._validateForm(data), true);
        });

        it('debe rechazar un email con formato incorrecto', () => {
            fillValidForm();
            elements.get('email').value = 'correo-no-valido';

            const data = view._collectFormData();

            assert.equal(view._validateForm(data), false);
        });

        it('debe rechazar un DNI cuya letra de control no corresponda (módulo 23)', () => {
            fillValidForm();
            elements.get('dni').value = '12345678A';

            const data = view._collectFormData();

            assert.equal(view._validateForm(data), false);
            assert.equal(elements.get('dni-error').textContent, 'La letra de control del DNI no es válida.');
        });
    });

    describe('Mensajes y errores', () => {

        it('debe mostrar un mensaje de error', () => {
            view.showErrorMessage('Ha ocurrido un error');

            assert.equal(
                elements.get('feedback-message').textContent,
                'Ha ocurrido un error'
            );
            assert.equal(
                elements.get('feedback-banner').classList.contains('error'),
                true
            );
        });

        it('debe mostrar un mensaje de éxito', () => {
            view.showSuccessMessage('Paciente registrado');

            assert.equal(
                elements.get('feedback-message').textContent,
                'Paciente registrado'
            );
            assert.equal(
                elements.get('feedback-banner').classList.contains('success'),
                true
            );
        });

        it('debe limpiar los mensajes de feedback', () => {
            view.showErrorMessage('Error');
            view.clearFeedback();

            assert.equal(elements.get('feedback-message').textContent, '');
            assert.equal(
                elements.get('feedback-banner').classList.contains('visible'),
                false
            );
        });

        it('debe mostrar un error en un campo', () => {
            view.showFieldError('dni', 'DNI incorrecto');

            assert.equal(
                elements.get('dni-error').textContent,
                'DNI incorrecto'
            );
            assert.equal(elements.get('dni-error').hidden, false);
            assert.equal(
                elements.get('dni').classList.contains('input-error'),
                true
            );
            assert.equal(elements.get('dni').getAttribute('aria-invalid'), 'true');
        });

        it('debe limpiar los errores de los campos', () => {
            view.showFieldError('dni', 'DNI incorrecto');
            view.clearFieldErrors();

            assert.equal(elements.get('dni-error').textContent, '');
            assert.equal(elements.get('dni-error').hidden, true);
            assert.equal(
                elements.get('dni').classList.contains('input-error'),
                false
            );
        });
    });

    describe('Registro del paciente', () => {

        it('debe ejecutar el callback cuando los datos son válidos', () => {
            fillValidForm();

            let receivedData = null;
            view.onRegisterSubmit(data => {
                receivedData = data;
            });

            view._submitForm();

            assert.notEqual(receivedData, null);
            assert.equal(receivedData.dni, '12345678Z');
            assert.equal(receivedData.firstName, 'Ana');
        });

        it('no debe ejecutar el callback si los datos no son válidos', () => {
            fillValidForm();
            elements.get('dni').value = 'incorrecto';

            let callbackCalled = false;
            view.onRegisterSubmit(() => {
                callbackCalled = true;
            });

            view._submitForm();

            assert.equal(callbackCalled, false);
        });
    });

    describe('Estado de carga y limpieza', () => {

        it('debe activar el estado de carga', () => {
            view.setLoading(true);

            assert.equal(elements.get('register-patient-btn').disabled, true);
            assert.equal(elements.get('clear-form-btn').disabled, true);
            assert.equal(
                elements.get('submit-btn-text').textContent,
                'Registrando...'
            );
        });

        it('debe desactivar el estado de carga', () => {
            view.setLoading(true);
            view.setLoading(false);

            assert.equal(elements.get('register-patient-btn').disabled, false);
            assert.equal(elements.get('clear-form-btn').disabled, false);
            assert.equal(
                elements.get('submit-btn-text').textContent,
                'Registrar paciente'
            );
        });

        it('debe limpiar el formulario y los mensajes', () => {
            fillValidForm();
            view.showErrorMessage('Error');
            view.showFieldError('dni', 'DNI incorrecto');

            view.clearForm();

            assert.equal(elements.get('dni').value, '');
            assert.equal(elements.get('first-name').value, '');
            assert.equal(elements.get('feedback-message').textContent, '');
            assert.equal(elements.get('dni-error').hidden, true);
        });
    });
});
