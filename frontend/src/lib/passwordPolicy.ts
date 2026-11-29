export function passwordRequirements(password: string) {
    return {
        length: password.length >= 12 && password.length <= 128,
        uppercase: /[A-Z]/.test(password),
        lowercase: /[a-z]/.test(password),
        number: /[0-9]/.test(password),
        symbol: /[^A-Za-z0-9]/.test(password),
    }
}

export function isPasswordValid(password: string) {
    return Object.values(passwordRequirements(password)).every(Boolean)
}

export function passwordStrength(password: string) {
    const matched = Object.values(passwordRequirements(password)).filter(Boolean).length
    return {
        score: matched,
        label: matched <= 2 ? 'Weak' : matched <= 3 ? 'Fair' : matched === 4 ? 'Good' : 'Strong',
    }
}

function secureIndex(max: number) {
    const range = 256 - (256 % max)
    const byte = new Uint8Array(1)
    do {
        crypto.getRandomValues(byte)
    } while (byte[0] >= range)
    return byte[0] % max
}

export function generateSecurePassword(length = 20) {
    if (!globalThis.crypto?.getRandomValues) {
        throw new Error('Secure password generation is not available in this browser.')
    }
    if (length < 16 || length > 128) {
        throw new Error('Generated passwords must be between 16 and 128 characters.')
    }

    const groups = ['ABCDEFGHJKLMNPQRSTUVWXYZ', 'abcdefghijkmnopqrstuvwxyz', '23456789', '!@#$%*-_']
    const alphabet = groups.join('')
    const characters = groups.map((group) => group[secureIndex(group.length)])
    while (characters.length < length) characters.push(alphabet[secureIndex(alphabet.length)])
    for (let index = characters.length - 1; index > 0; index--) {
        const other = secureIndex(index + 1)
        ;[characters[index], characters[other]] = [characters[other], characters[index]]
    }
    return characters.join('')
}
