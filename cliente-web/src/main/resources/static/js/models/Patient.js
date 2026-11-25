
/**
 * Represents a patient in the registration form.
 */
export class Patient {

    constructor({
        dni,
        sip,
        firstName,
        lastName,
        birthDate,
        gender,
        phone = '',
        email = '',
        address = ''
    }) {
        this.dni = dni;
        this.sip = sip;
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthDate = birthDate;
        this.gender = gender;
        this.phone = phone;
        this.email = email;
        this.address = address;
    }
}
